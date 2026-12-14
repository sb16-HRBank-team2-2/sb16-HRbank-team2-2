#!/usr/bin/env python3
"""
동시 접속자를 단계별로 늘리며 부하 테스트를 실행하고 결과 표를 만든다.

실행:  ulimit -n 10240 && python3 performance/run-steps.py
옵션:  --steps 100,200,300  --sleep 1  --base-url http://localhost:8080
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


def actuator(base, name):
    try:
        with urllib.request.urlopen(f"{base}/actuator/metrics/{name}", timeout=2) as r:
            return json.load(r)["measurements"][0]["value"]
    except Exception:
        return None


class DbSampler(threading.Thread):
    """테스트 중 DB 커넥션 사용 수와 대기 수의 최댓값을 1초마다 기록한다."""

    def __init__(self, base):
        super().__init__(daemon=True)
        self.base = base
        self.stop = threading.Event()
        self.max_active = 0
        self.max_pending = 0

    def run(self):
        while not self.stop.is_set():
            active = actuator(self.base, "hikaricp.connections.active")
            pending = actuator(self.base, "hikaricp.connections.pending")
            if active is not None:
                self.max_active = max(self.max_active, active)
            if pending is not None:
                self.max_pending = max(self.max_pending, pending)
            time.sleep(1)


def run_step(vus, sleep, base, raw_dir):
    out = raw_dir / f"summary-{vus}.json"
    sampler = DbSampler(base)
    sampler.start()
    subprocess.run(
        ["k6", "run", "--quiet", "--summary-export", str(out),
         "-e", f"VUS={vus}", "-e", f"SLEEP={sleep}", "-e", f"BASE_URL={base}",
         str(ROOT / "load-test.js")],
        check=False,
    )
    sampler.stop.set()
    sampler.join()

    m = json.loads(out.read_text(encoding="utf-8"))["metrics"]
    duration = m["http_req_duration"]
    return {
        "vus": vus,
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


def fmt(v):
    return "-" if v is None else f"{v:.1f}"


def table(rows, sleep):
    lines = [
        f"쉬는 시간: 요청 후 {sleep}초 / 각 단계: 10초 증가 → 30초 유지 → 10초 감소",
        "",
        "| 동시 접속자 | 총 요청 | 초당 처리량 | 실패율 | p50(ms) | p95(ms) | 최대(ms) | DB 커넥션 최대 사용 | DB 커넥션 최대 대기 |",
        "|---|---|---|---|---|---|---|---|---|",
    ]
    for r in rows:
        lines.append(
            f"| {r['vus']}명 | {r['requests']:,} | {r['tps']:.1f} | {r['failed'] * 100:.2f}% "
            f"| {fmt(r['p50'])} | {fmt(r['p95'])} | {fmt(r['max'])} "
            f"| {r['db_active']:.0f} | {r['db_pending']:.0f} |")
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

    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M") + "-" + args.label
    pool = actuator(args.base_url, "hikaricp.connections.max")
    print(f"라벨: {args.label} / DB 커넥션 최대: {pool}", flush=True)
    raw_dir = ROOT / "results" / "raw" / stamp
    raw_dir.mkdir(parents=True, exist_ok=True)

    rows = []
    steps = [int(s) for s in args.steps.split(",")]
    for i, vus in enumerate(steps):
        print(f"\n===== {vus}명 테스트 시작 (약 50초)", flush=True)
        row = run_step(vus, args.sleep, args.base_url, raw_dir)
        rows.append(row)
        print(f"→ 초당 {row['tps']:.1f}건, 실패율 {row['failed'] * 100:.2f}%, "
              f"p95 {row['p95']:.1f}ms, DB 대기 최대 {row['db_pending']:.0f}", flush=True)
        if row["failed"] > 0.01 or row["p95"] > 500:
            print(f"⛔ {vus}명에서 기준 초과(실패율 1% 또는 p95 500ms). 여기서 멈춥니다.")
            break
        if i < len(steps) - 1:
            time.sleep(args.cooldown)

    result = table(rows, args.sleep)
    out = ROOT / "results" / f"steps-{stamp}.md"
    out.write_text(f"# 단계별 부하 테스트 ({stamp}, DB 커넥션 {pool})\n\n{result}\n", encoding="utf-8")
    (ROOT / "results" / f"steps-{stamp}.json").write_text(
        json.dumps({"label": args.label, "pool": pool, "rows": rows}, ensure_ascii=False, indent=2),
        encoding="utf-8")
    print("\n" + result)
    print(f"\n📄 결과 저장: {out.relative_to(ROOT.parent)}")


if __name__ == "__main__":
    main()
