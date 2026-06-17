import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const SCENARIO = (__ENV.SCENARIO || 'register').toLowerCase();
const TARGET_RPS = Number(__ENV.TARGET_RPS || 500);
const DURATION = __ENV.DURATION || '30s';
const PASSWORD = __ENV.PASSWORD || 'password123';
const USERS_FILE = __ENV.USERS_FILE || '../data/users.json';

export const options = {
  scenarios: {
    auth_load: {
      executor: 'constant-arrival-rate',
      rate: TARGET_RPS,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: Math.min(TARGET_RPS, 250),
      maxVUs: TARGET_RPS * 2,
      exec: SCENARIO === 'login' ? 'login' : 'register',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.10'],
    http_req_duration: ['p(95)<2000'],
    http_reqs: [`rate>=${Math.floor(TARGET_RPS * 0.85)}`],
  },
};

function clientIp() {
  return `203.${__VU % 255}.${__ITER % 255}.${(__VU + __ITER) % 255}`;
}

function jsonHeaders() {
  return {
    'Content-Type': 'application/json',
    'X-Forwarded-For': clientIp(),
  };
}

export function setup() {
  if (SCENARIO !== 'login') {
    return { users: [] };
  }

  let users;
  try {
    users = JSON.parse(open(USERS_FILE));
  } catch (error) {
    throw new Error(
      `Login load test requires seeded users at ${USERS_FILE}. Run: ./load-test/seed-users.sh`,
    );
  }

  if (!Array.isArray(users) || users.length === 0) {
    throw new Error(`No users found in ${USERS_FILE}. Run: ./load-test/seed-users.sh`);
  }

  return { users };
}

export function register() {
  const identifier = `load-${__VU}-${__ITER}-${Date.now()}@loadtest.local`;
  const response = http.post(
    `${BASE_URL}/auth/register`,
    JSON.stringify({ identifier, password: PASSWORD }),
    { headers: jsonHeaders(), tags: { name: 'register' } },
  );

  check(response, {
    'register status 200': (r) => r.status === 200,
  });
}

export function login(data) {
  const user = data.users[(__VU + __ITER) % data.users.length];
  const response = http.post(
    `${BASE_URL}/auth/login`,
    JSON.stringify({ identifier: user.identifier, password: user.password }),
    { headers: jsonHeaders(), tags: { name: 'login' } },
  );

  check(response, {
    'login status 200': (r) => r.status === 200,
  });
}

export function handleSummary(summary) {
  const rate = summary.metrics.http_reqs?.values?.rate ?? 0;
  const p95 = summary.metrics.http_req_duration?.values?.['p(95)'] ?? 0;
  const failed = summary.metrics.http_req_failed?.values?.rate ?? 0;

  return {
    stdout: [
      '',
      `Scenario : ${SCENARIO}`,
      `Target   : ${TARGET_RPS} req/s for ${DURATION}`,
      `Achieved : ${rate.toFixed(1)} req/s`,
      `p95      : ${p95.toFixed(0)} ms`,
      `Failed   : ${(failed * 100).toFixed(2)}%`,
      '',
    ].join('\n'),
  };
}
