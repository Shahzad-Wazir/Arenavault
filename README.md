# ArenaVault — High-Concurrency VIP Pass & Limited Drop Engine
**Live Demo:** https://arenavault.onrender.com/

ArenaVault is a production-grade booking and limited-drop platform (Sports VIP Boxes, Esports LAN Passes, and Signed Merch) engineered to solve **flash-sale overselling**, **abandoned seat holds**, and **duplicate payment retries** under heavy concurrent traffic.

---

## Key Engineering Highlights

- **Zero Overselling (Atomic Redis Lua Script):** Stock checks and decrements execute inside a single atomic Redis Lua script (`reserve_stock.lua`), eliminating race conditions at sub-millisecond speed without locking PostgreSQL rows on every browse/reserve hit.
- **Two-Phase Seat Hold & Auto-Reclaim:** Reserved passes are locked for **5 minutes (`300s` TTL)** using paired Redis keys (`hold:{id}` + `hold:shadow:{id}`). If a user abandons checkout, a **Redis Keyspace Expiry Listener** (`ExpiredHoldReclaimer`) automatically returns the stock to the live pool.
- **ACID Checkout + Optimistic Locking:** Final order confirmation runs inside a PostgreSQL transaction with `@Version` optimistic locking and an automatic retry loop (`TransactionTemplate`) to handle concurrent DB writes cleanly.
- **2-Layer Idempotency (`Idempotency-Key`):** Prevents duplicate orders on network retries or double-clicks using a 24-hour Redis cache backed by a PostgreSQL `UNIQUE` constraint on `idempotency_key`.
- **Stateless JWT Auth & RBAC:** Spring Security + `BCrypt` password hashing + `HMAC-SHA256` JWT tokens with role-based access (`USER` vs `ORGANIZER`) and hold-ownership verification (IDOR protection).

---

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.1.3, Spring Security, Spring Data JPA, Spring Data Redis, Virtual Threads
- **Databases:** PostgreSQL 16 (`@Version` optimistic locking, `UNIQUE` constraints), Redis 7 (Lua scripting + `--notify-keyspace-events Ex`)
- **Frontend:** Vanilla JS + Tailwind CSS (served statically from Spring Boot)
- **DevOps & Testing:** Docker, Docker Compose, Grafana `k6`

---

## Verified Concurrency Benchmark (`k6`)

Tested locally with **1,000 concurrent reservation requests** competing for **50 available passes**:

| Metric | Result |
| :--- | :--- |
| **Total Requests / Iterations** | 1,000 (`481 req/s`) |
| **Available Stock Seeded** | 50 passes |
| **Confirmed Orders** | **50** (Exact match) |
| **Oversells** | **0** |
| **Final Stock Sync** | `Redis: 0` \| `Postgres: 0 / 50` |
| **p(95) Latency** | `274.62 ms` |

Run the benchmark yourself:
```bash
k6 run load-test/flash-sale-test.js
