# ShopFusion Frontend

A React + Vite + Tailwind frontend wired to the corrected Spring Boot Ecommerce backend.

## Features
- JWT login/register
- role-aware navigation (USER / ADMIN)
- creative responsive product discovery UI
- product quick view
- cart add/update/remove/clear
- order creation and history
- order detail/status timeline
- PayPal checkout in a separate tab
- automatic PayPal status polling
- automatic backend capture after PayPal reports `APPROVED`
- payment resume/reconciliation UI
- admin product create/update/archive panel
- API error + validation toasts

## Run

1. Start the Spring Boot backend on port `8080`.
2. Copy `.env.example` to `.env` if you need a custom backend URL.
3. Install and run:

```bash
npm install
npm run dev
```

Open `http://localhost:5173`.

The backend already allows CORS for `http://localhost:5173` by default.

## Admin access
Registration creates `USER` accounts. To test the admin panel, make one user an `ADMIN` in MySQL, then log in again so the new role is included in the JWT:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'your@email.com';
```

## PayPal UX
On an unpaid order, press **Pay with PayPal**. ShopFusion:
1. calls `POST /api/payments/{orderId}`;
2. opens the returned PayPal approval URL in a new tab;
3. polls `GET /api/payments/{orderId}/status` in the original tab;
4. when PayPal returns `APPROVED`, calls `POST /api/payments/capture/{orderId}` automatically;
5. refreshes the order to `PAID / COMPLETED`.

This works with your existing backend return URL; no frontend callback endpoint is required.
