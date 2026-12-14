// HR Bank 조회 API 부하 테스트
// 실행: k6 run performance/load-test.js
// 다른 주소: k6 run -e BASE_URL=https://... performance/load-test.js
// 최대 처리량: k6 run -e VUS=50 -e SLEEP=0 performance/load-test.js
import http from "k6/http";
import { check, sleep } from "k6";

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const VUS = Number(__ENV.VUS || 20);
const SLEEP = Number(__ENV.SLEEP ?? 1);

export const options = {
  stages: [
    { duration: "10s", target: VUS },
    { duration: "30s", target: VUS },
    { duration: "10s", target: 0 },
  ],
  thresholds: {
    http_req_failed: ["rate<0.01"],
    http_req_duration: ["p(95)<500"],
    "http_req_duration{api:직원 목록}": ["p(95)<500"],
    "http_req_duration{api:이력 목록}": ["p(95)<500"],
    "http_req_duration{api:이력 건수}": ["p(95)<500"],
  },
};

const endpoints = [
  { name: "직원 목록", url: "/api/employees?size=10" },
  { name: "이력 목록", url: "/api/change-logs?size=10" },
  { name: "이력 건수", url: "/api/change-logs/count" },
];

export default function () {
  for (const e of endpoints) {
    const res = http.get(`${BASE_URL}${e.url}`, { tags: { api: e.name } });
    check(res, { [`${e.name} 200`]: (r) => r.status === 200 });
  }
  if (SLEEP > 0) sleep(SLEEP);
}
