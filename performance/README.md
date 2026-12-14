# 성능 테스트

조회 API(직원 목록, 변경 이력 목록, 변경 이력 건수)에 동시 접속자를 단계별로 늘려 가며 부하를 걸고, 응답 시간과 DB 커넥션 사용량을 측정합니다.

## 1. 준비 (처음 한 번)

```bash
brew install k6
k6 version
```

## 2. 앱 실행

IntelliJ → 실행 구성 편집 → **환경 변수**에 한 줄씩 추가합니다.

| 이름 | 값 | 설명 |
|---|---|---|
| `SQL_LOG` | `false` | SQL 콘솔 출력 끄기 (켜 두면 측정값이 느려짐) |
| `SQL_LOG_LEVEL` | `INFO` | SQL 로그 끄기 |
| `DB_POOL_SIZE` | `20` | DB 커넥션 수 (생략하면 기본 10) |

앱이 켜졌는지 확인합니다.

```bash
curl -s http://localhost:8080/actuator/health
curl -s http://localhost:8080/actuator/metrics/hikaricp.connections.max
```

`{"status":"UP"}`이 나오고, 두 번째 결과의 `value`가 설정한 커넥션 수와 같으면 됩니다.

## 3. 단계별 부하 테스트

```bash
ulimit -n 10240
python3 performance/run-steps.py --label 이름
```

- 동시 접속자 100 → 200 → 300 → 500 → 700 → 1000명 (약 6분)
- 각 사용자: API 3개를 순서대로 호출한 뒤 1초 쉼
- 각 단계: 10초 증가 → 30초 유지 → 10초 감소, 단계 사이 10초 휴식
- 다음 중 하나라도 해당하면 그 단계에서 멈춤: k6 실패, 실패율 1% 초과, 전체 또는 API별 p95 500ms 이상

| 옵션 | 예 | 설명 |
|---|---|---|
| `--label` | `pool20` | 결과 파일 이름에 붙는 이름 |
| `--steps` | `100,150,200` | 동시 접속자 단계 |
| `--sleep` | `0` | 사용자가 쉬는 시간(초). 0이면 쉬지 않고 요청 |

결과는 `performance/results/steps-<시각>-<라벨>.md`(표)와 `.json`(비교용)으로 저장됩니다.

## 4. 결과 읽는 법

| 항목 | 의미 |
|---|---|
| 초당 처리량 | 1초에 처리한 요청 수 |
| p50 / p95 | 요청의 50% / 95%가 이 시간 안에 끝남. 평균보다 p95를 기준으로 봄 |
| DB 커넥션 최대 사용 | 설정한 커넥션 수와 같으면 커넥션이 모두 사용 중이었다는 뜻 |
| DB 커넥션 최대 대기 | 0보다 크면 커넥션을 기다린 요청이 있었다는 뜻. 약 190에서 멈추면 Tomcat 스레드(200개)가 모두 대기 중 |
| 측정 불가 | Actuator 조회에 실패해 값을 얻지 못함 (실제 0과 다름) |

## 5. 설정별 비교

커넥션 수를 바꿔 가며 같은 테스트를 돌립니다. 실행 사이마다 IntelliJ에서 `DB_POOL_SIZE`를 바꾸고 앱을 다시 실행합니다.

```bash
python3 performance/run-steps.py --label pool10
python3 performance/run-steps.py --label pool20
python3 performance/run-steps.py --label pool30
```

## 6. k6만 직접 실행

```bash
k6 run performance/load-test.js
k6 run -e VUS=50 -e SLEEP=0 performance/load-test.js
```

## 주의

- **Railway 배포 주소에는 실행하지 않습니다.** 체험판 크레딧이 빨리 줄고 다른 팀원 테스트에도 영향을 줍니다.
- 측정 중에는 다른 무거운 앱을 끕니다. 다른 앱이 CPU를 쓰면 결과가 튑니다.
- 결과는 컴퓨터 사양에 따라 다릅니다. 같은 컴퓨터에서 잰 결과끼리만 비교합니다.
- 앱, DB, k6가 같은 컴퓨터에서 돌기 때문에 실제 서버 성능과는 다릅니다.

## 지금까지 결과 (2026-12-14)

DB 커넥션 10 → 20으로 늘리자 700명 이상에서 p95가 190~230ms → 30~50ms로 줄었습니다. 30은 추가 효과가 작아 **권장값은 20**입니다. 자세한 비교: [`results/pool-comparison.md`](results/pool-comparison.md)

다만 **기본값은 10으로 유지**합니다. 로컬 단일 인스턴스 측정만으로는 배포 환경의 DB 연결 상한을 검증할 수 없기 때문입니다. 배포 환경에는 DB 연결 상한(`max_connections`)을 확인한 뒤 환경 변수 `DB_POOL_SIZE`로 적용합니다. 배포 중에는 구·신 인스턴스가 겹치므로 `인스턴스 수 × 2 × 풀 크기 + 다른 연결`이 `max_connections`보다 충분히 작아야 합니다.
