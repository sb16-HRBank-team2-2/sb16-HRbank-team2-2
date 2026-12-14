#!/usr/bin/env python3
"""
동시 접속자를 단계별로 늘리며 부하 테스트를 실행하고 결과 표를 만든다.

실행:  ulimit -n 10240 && python3 performance/run-steps.py --label pool20
옵션:  --steps 100,200,300  --sleep 1  --base-url http://localhost:8080

각 가상 사용자는 API 3개(직원 목록, 이력 목록, 이력 건수)를 순서대로 호출한 뒤 --sleep 초 쉰다.
다음 중 하나라도 해당하면 그 단계에서 멈춘다.
- k6가 실패로 끝남(기준 초과 포함)
- 실패율 1% 초과
- 전체 또는 API별 p95가 500ms 이상
"""
import argparse
import datetime
import json
import pathlib
import subprocess
import threading
import time
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent
APIS = ["직원 목록", "이력 목록", "이력 건수"]
FAIL_RATE_LIMIT = 0.01
P95_LIMIT_MS = 500


def actuator(base, name):
    try:
        with urllib.request.urlopen(f"{base}/actuator/metrics/{name}", timeout=2) as r:
            return json.load(r)["measurements"][0]["value"]
    except Exception:
        return None


class DbSampler(threading.Thread):
    """테스트 중 DB 커넥션 사용 수와 대기 수의 최댓값을 1초마다 기록한다.
    한 번도 조회하지 못하면 None으로 남겨 '측정 불가'와 '실제 0'을 구분한다."""

    def __init__(self, base):
        super().__init__(daemon=True)
        self.base = base
        self.stop = threading.Event()
        self.max_active = None
        self.max_pending = None

    def run(self):
        while not self.stop.is_set():
            active = actuator(self.base, "hikaricp.connections.active")
            pending = actuator(self.base, "hikaricp.connections.pending")
            if active is not None:
                self.max_active = active if self.max_active is None else max(self.max_active, active)
            if pending is not None:
                self.max_pending = pending if self.max_pending is None else max(self.max_pending, pending)
            time.sleep(1)


def run_step(vus, sleep, base, run_dir):
    out = run_dir / f"summary-{vus}.json"
    out.unlink(missing_ok=True)

    sampler = DbSampler(base)
    sampler.start()
    proc = subprocess.run(
        ["k6", "run", "--quiet", "--summary-export", str(out),
         "-e", f"VUS={vus}", "-e", f"SLEEP={sleep}", "-e", f"BASE_URL={base}",
         str(ROOT / "load-test.js")],
        check=False,
    )
    sampler.stop.set()
    sampler.join()

    if not out.exists():
        raise SystemExit(f"⛔ {vus}명: k6가 요약을 만들지 못했습니다(종료 코드 {proc.returncode}).")

    m = json.loads(out.read_text(encoding="utf-8"))["metrics"]
    duration = m["http_req_duration"]
    return {
        "vus": vus,
        "k6_exit": proc.returncode,
        "requests": int(m["http_reqs"]["count"]),
        "tps": m["http_reqs"]["rate"],
        "failed": m["http_req_failed"].get("value", 0),
        "p50": duration["med"],
        "p95": duration["p(95)"],
        "max": duration["max"],
        "api_p95": {a: m.get(f"http_req_duration{{api:{a}}}", {}).get("p(95)") for a in APIS},
        "db_active": sampler.max_active,
        "db_pending": sampler.max_pending,
    }


def stop_reasons(row):
    reasons = []
    if row["k6_exit"] != 0:
        reasons.append(f"k6 종료 코드 {row['k6_exit']}")
    if row["failed"] > FAIL_RATE_LIMIT:
        reasons.append(f"실패율 {row['failed'] * 100:.2f}%")
    if row["p95"] >= P95_LIMIT_MS:
        reasons.append(f"전체 p95 {row['p95']:.1f}ms")
    for api, p95 in row["api_p95"].items():
        if p95 is not None and p95 >= P95_LIMIT_MS:
            reasons.append(f"{api} p95 {p95:.1f}ms")
    return reasons


def fmt(v, digits=1):
    return "측정 불가" if v is None else f"{v:.{digits}f}"


def table(rows, sleep):
    lines = [
        f"각 사용자: API 3개를 순서대로 호출한 뒤 {sleep:g}초 쉼 / 각 단계: 10초 증가 → 30초 유지 → 10초 감소",
        "",
        "| 동시 접속자 | 총 요청 | 초당 처리량 | 실패율 | p50(ms) | p95(ms) | 최대(ms) | DB 커넥션 최대 사용 | DB 커넥션 최대 대기 |",
        "|---|---|---|---|---|---|---|---|---|",
    ]
    for r in rows:
        lines.append(
            f"| {r['vus']}명 | {r['requests']:,} | {r['tps']:.1f} | {r['failed'] * 100:.2f}% "
            f"| {fmt(r['p50'])} | {fmt(r['p95'])} | {fmt(r['max'])} "
            f"| {fmt(r['db_active'], 0)} | {fmt(r['db_pending'], 0)} |")
    lines += ["", "| 동시 접속자 | " + " | ".join(f"{a} p95(ms)" for a in APIS) + " |",
              "|---|" + "---|" * len(APIS)]
    for r in rows:
        lines.append(f"| {r['vus']}명 | " + " | ".join(fmt(r["api_p95"][a]) for a in APIS) + " |")
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--steps", default="100,200,300,500,700,1000")
    parser.add_argument("--sleep", type=float, default=1)
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--cooldown", type=int, default=10)
    parser.add_argument("--label", default="run")
    args = parser.parse_args()

    # 실행마다 초 단위 폴더를 새로 만들어, 다른 실행의 요약을 읽거나 덮어쓰지 않게 한다.
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S") + "-" + args.label
    run_dir = ROOT / "results" / "raw" / stamp
    run_dir.mkdir(parents=True, exist_ok=False)

    pool = actuator(args.base_url, "hikaricp.connections.max")
    print(f"라벨: {args.label} / DB 커넥션 최대: {fmt(pool, 0)}", flush=True)

    rows = []
    stopped = None
    steps = [int(s) for s in args.steps.split(",")]
    for i, vus in enumerate(steps):
        print(f"\n===== {vus}명 테스트 시작 (약 50초)", flush=True)
        row = run_step(vus, args.sleep, args.base_url, run_dir)
        rows.append(row)
        print(f"→ 초당 {row['tps']:.1f}건, 실패율 {row['failed'] * 100:.2f}%, "
              f"p95 {row['p95']:.1f}ms, DB 대기 최대 {fmt(row['db_pending'], 0)}", flush=True)
        reasons = stop_reasons(row)
        if reasons:
            stopped = f"{vus}명에서 중단: " + ", ".join(reasons)
            print(f"⛔ {stopped}")
            break
        if i < len(steps) - 1:
            time.sleep(args.cooldown)

    result = table(rows, args.sleep)
    if stopped:
        result += f"\n\n⛔ {stopped}"
    header = f"# 단계별 부하 테스트 ({stamp}, DB 커넥션 {fmt(pool, 0)})"
    (ROOT / "results" / f"steps-{stamp}.md").write_text(f"{header}\n\n{result}\n", encoding="utf-8")
    (ROOT / "results" / f"steps-{stamp}.json").write_text(
        json.dumps({"label": args.label, "pool": pool, "stopped": stopped, "rows": rows},
                   ensure_ascii=False, indent=2),
        encoding="utf-8")
    print("\n" + result)
    print(f"\n📄 결과 저장: performance/results/steps-{stamp}.md")


if __name__ == "__main__":
    main()
