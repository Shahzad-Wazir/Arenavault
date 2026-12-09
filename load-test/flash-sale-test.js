import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

http.setResponseCallback(http.expectedStatuses(200, 201, 409));

const BASE_URL = 'http://localhost:8080';

const reservedOrders = new Counter('reserved_holds');
const confirmedOrders = new Counter('confirmed_orders');
const rejectedOutOfStock = new Counter('rejected_out_of_stock');

export const options = {
  scenarios: {
    flash_sale_burst: {
      executor: 'per-vu-iterations',
      vus: 200,
      iterations: 5,
      maxDuration: '30s',
    },
  },
};

function login(email, password) {
  const res = http.post(
    `${BASE_URL}/api/v1/auth/login`,
    JSON.stringify({ email, password }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  if (res.status !== 200) {
    throw new Error(`Login failed for ${email}: ${res.status} ${res.body}`);
  }
  return res.json('token');
}

export function setup() {
  const organizerToken = login('admin@arenavault.in', 'Admin@123');
  const userToken = login('shahzad@arenavault.in', 'Pass@123');

  const sku = `K6-DROP-${Date.now()}`;
  const createRes = http.post(
    `${BASE_URL}/api/v1/inventory`,
    JSON.stringify({
      skuCode: sku,
      name: 'ArenaVault k6 Concurrency Benchmark',
      totalStock: 50,
      priceCents: 249900,
    }),
    {
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${organizerToken}`,
      },
    }
  );

  if (createRes.status !== 201) {
    throw new Error(`Failed to seed benchmark drop: ${createRes.status} ${createRes.body}`);
  }

  const itemId = createRes.json('id');
  console.log(`Seeded 50-unit benchmark drop (${sku}) -> ID: ${itemId}`);
  return { itemId, userToken };
}

export default function (data) {
  const reserveRes = http.post(
    `${BASE_URL}/api/v1/reservations`,
    JSON.stringify({
      userId: `k6-vu-${__VU}`,
      itemId: data.itemId,
      quantity: 1,
    }),
    {
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${data.userToken}`,
      },
    }
  );

  check(reserveRes, {
    'reserve returned 201 or 409': (r) => r.status === 201 || r.status === 409,
  });

  if (reserveRes.status === 409) {
    rejectedOutOfStock.add(1);
    return;
  }

  if (reserveRes.status === 201) {
    reservedOrders.add(1);
    const holdId = reserveRes.json('holdId');
    const idempKey = `k6-${__VU}-${__ITER}-${Date.now()}`;

    const confirmRes = http.post(
      `${BASE_URL}/api/v1/orders/confirm`,
      JSON.stringify({
        holdId: holdId,
        paymentToken: 'tok_k6_upi',
      }),
      {
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${data.userToken}`,
          'Idempotency-Key': idempKey,
        },
      }
    );

    const ok = check(confirmRes, {
      'confirm returned 200': (r) => r.status === 200,
    });
    if (ok) {
      confirmedOrders.add(1);
    }
  }
}

export function teardown(data) {
  const res = http.get(`${BASE_URL}/api/v1/inventory/${data.itemId}`);
  if (res.status === 200) {
    const body = res.json();
    console.log(
      `FINAL STOCK CHECK -> Redis: ${body.liveRedisStock} | Postgres: ${body.availableStock} / ${body.totalStock}`
    );
  }
}