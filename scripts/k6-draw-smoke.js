import http from 'k6/http'
import { check, sleep } from 'k6'

export const options = {
  vus: __ENV.VUS ? parseInt(__ENV.VUS) : 10,
  duration: __ENV.DURATION || '15s',
}

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api'
const USER_ID = __ENV.USER_ID || '1'

function post(path, body) {
  const headers = { 'Content-Type': 'application/json', 'X-User-Id': USER_ID }
  return http.post(`${BASE_URL}${path}`, JSON.stringify(body), { headers })
}

export default function () {
  const idem = `k6-${Math.random().toString(36).slice(2)}-${Date.now()}`
  const payload = { poolId: 2, mode: 'infinite', count: 1, idempotencyKey: idem }
  const res = post('/draw/orders', payload)
  check(res, {
    'status 200': (r) => r.status === 200,
    'has body': (r) => !!r.body,
  })
  sleep(0.2)
}


