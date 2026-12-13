# TechMarket

Full-stack ecommerce app.

| Layer | Technology |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5, Spring Security (stateless JWT), Spring Data JPA, Flyway |
| Database | PostgreSQL 16 |
| Cache and carts | Redis 7 (catalog cache, per-user and per-guest shopping carts) |
| Frontend | React 19 + TypeScript, Vite, Tailwind CSS, React Router |
| Payments | Stripe Checkout in **test mode** (plus Cash on Delivery) |

```
ecommerce-backend/    Spring Boot API (Maven)        -> http://localhost:5001
ecommerce-frontend/   React + TypeScript storefront  -> http://localhost:5173
docker-compose.yml    PostgreSQL + Redis for local development
```

## How it works

- **Auth**: `POST /api/users/login` returns a JWT. The frontend sends it as `Authorization: Bearer ...`. Passwords are BCrypt hashed. The secret comes from `JWT_SECRET` (the app refuses to start without 32+ characters).
- **Cart in Redis**: a hash per owner (`cart:user:<id>` or `cart:guest:<uuid>`) holding product id to quantity, with a sliding TTL. Guests are identified by a UUID the browser keeps (`X-Cart-Id` header). On login the guest cart is merged into the user's cart. Names, prices and stock are always read from PostgreSQL, never from the cart.
- **Cache in Redis**: product lists, product details and categories are cached for 10 minutes and evicted whenever products, stock or categories change. If Redis is down the site still works, just uncached.
- **Server-side pricing**: checkout takes the cart from Redis and recomputes shipping, promo codes (`WELCOME10`, `SAVE20`, `FREESHIP`), 15% tax and the total. Prices sent by the browser are ignored. Stock is reserved with an atomic `UPDATE ... WHERE stock >= qty`, so two buyers can never oversell the last item.
- **Stripe (test mode)**: placing a card order creates a Stripe Checkout Session and redirects the browser to Stripe's hosted page, so card numbers never reach this app. The order stays `pending` until Stripe confirms payment (browser return, webhook, or the periodic sweep, all idempotent). Cancelling or abandoning the payment restocks the items and keeps the cart. **The app refuses to start with a live key; only `sk_test_...` is accepted.**

## Quick start

Requirements: JDK 21+, Maven 3.9+, Node 20+ (22 recommended), and either Docker or local PostgreSQL 16 + Redis.

### 1. Database and Redis

```bash
cp ecommerce-backend/.env.example ecommerce-backend/.env
```

Edit `ecommerce-backend/.env`: set `DB_PASSWORD`, `JWT_SECRET` (`openssl rand -hex 32`) and `ADMIN_PASSWORD`.

With Docker:

```bash
npm run services:up
```

Without Docker (Homebrew example):

```bash
brew install postgresql@16 redis && brew services start postgresql@16 && brew services start redis
createuser tech_market_app && createdb -O tech_market_app tech_market && createdb -O tech_market_app tech_market_test
psql -d postgres -c "ALTER ROLE tech_market_app WITH LOGIN PASSWORD 'your-db-password'"
```

Flyway creates the tables and seeds the catalog on first start. The admin account is created from `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

### 2. Run

```bash
npm run dev:backend      # terminal 1
npm run install:frontend && npm run dev:frontend   # terminal 2
```

Open http://localhost:5173. Sign in as the admin with the email and password from `.env` to reach `/admin`.

### 3. Turn on card payments (Stripe test mode)

1. Create a free Stripe account and copy your **test** secret key from https://dashboard.stripe.com/test/apikeys.
2. Put it in `ecommerce-backend/.env` as `STRIPE_SECRET_KEY=sk_test_...` and restart the backend.
3. Check out with "Pay by card". On the Stripe page use card `4242 4242 4242 4242`, any future expiry, any CVC.

The webhook is optional locally, because the confirmation page checks the payment with Stripe directly. To also test webhooks:

```bash
stripe listen --forward-to localhost:5001/api/payments/webhook
```

Copy the `whsec_...` it prints into `STRIPE_WEBHOOK_SECRET` and restart.

Without a Stripe key, card payment is shown as unavailable and Cash on Delivery still works.

## Tests

```bash
npm run verify
```

- **Backend** (`mvn test`): unit tests for pricing, JWT and the live-key guard, plus integration tests that run the real HTTP layer, security, PostgreSQL and Redis (only Stripe is faked): guest and card checkout, cancel and restock, webhook idempotency, oversell protection, role and ownership checks, cart merge. They use the separate `tech_market_test` database and Redis db 1, and refuse to run against any database whose name does not end in `_test`.
- **Frontend**: unit tests (Vitest), ESLint, TypeScript type check and a production build.

## API overview

| Area | Endpoints |
| --- | --- |
| Auth | `POST /api/users/register`, `POST /api/users/login`, `GET/PUT /api/users/profile` |
| Catalog | `GET /api/products` (keyword, category, minPrice, maxPrice, rating, sort, page, limit), `GET /api/products/{id}`, `GET /api/categories`, `POST /api/products/{id}/reviews` |
| Cart | `GET/DELETE /api/cart`, `POST /api/cart/items`, `PUT/DELETE /api/cart/items/{productId}`, `POST /api/cart/merge`, `GET /api/cart/quote` |
| Orders | `POST /api/orders` (guest or user), `GET /api/orders/myorders`, `GET /api/orders/{id}` |
| Payments | `GET /api/payments/config`, `GET /api/payments/confirm?session_id=`, `POST /api/payments/cancel?session_id=`, `POST /api/payments/webhook` |
| Admin | `/api/users`, product and category create/update/delete, `GET /api/orders/all`, `PUT /api/orders/{id}/status`, `GET /api/orders/stats/dashboard` |

Errors always come back as `{"message": "..."}`.

## Notes and limits

- Cancelling an already-paid card order in the admin panel restocks the items but does **not** refund it. Refund it from the Stripe dashboard.
- Rate limiting and email notifications are not implemented.
- Stripe Checkout is covered by unit and integration tests with a fake gateway. The real Stripe calls need your test key to exercise.
