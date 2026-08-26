# Ecommerce Backend - Corrected PayPal Version

Spring Boot 4 / Java 21 ecommerce REST API with JWT authentication, product management, cart, orders, inventory checks, and PayPal Orders v2 checkout.

## Main fixes in this version

- Products now support secure JPEG/PNG/WEBP image upload, replacement, removal, and public image serving.
- Product responses, cart items, and order items include `imageUrl` for frontend rendering.
- Product UPDATE now uses the same validated `ProductRequest` DTO as CREATE.
- Product DELETE is a soft archive (`available=false`) so historical orders are not broken.
- Product and cart database constraints are stronger.
- Order items snapshot the product name and price used at purchase time.
- Order and payment states use enums instead of arbitrary strings.
- PayPal checkout supports both `approve` and `payer-action` links.
- PayPal return/cancel URLs, currency, and environment are configurable.
- PayPal create and capture calls use persistent idempotency request IDs.
- Repeating `POST /api/payments/{orderId}` returns/synchronizes the existing PayPal order instead of blindly creating duplicates.
- Capture checks PayPal status before charging.
- Inventory is reserved immediately before capture using pessimistic row locks, preventing concurrent overselling.
- If PayPal completed but the local DB update was interrupted, a later status/capture call reconciles the local order to `PAID`.
- Expected payment/order state problems return 4xx; provider failures return 502 instead of generic 500.
- CORS is configurable for a future browser frontend.
- DB password, JWT secret, and PayPal secrets are no longer committed in `application.properties`.
- H2 test configuration is included so `contextLoads()` does not require your MySQL/PayPal credentials.

## Required software

- Java 21
- MySQL 8+
- Maven, or use `mvnw` / `mvnw.cmd`
- PayPal Developer Sandbox app

## 1. Create database

```sql
CREATE DATABASE ecommerce_db;
```

The project currently uses `spring.jpa.hibernate.ddl-auto=update` for development.

## 2. Set environment variables

`application.properties` expects secrets from environment variables.

### Windows PowerShell

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/ecommerce_db"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"

$env:JWT_SECRET="replace-this-with-a-long-random-secret-at-least-32-bytes"

$env:PAYPAL_CLIENT_ID="YOUR_SANDBOX_CLIENT_ID"
$env:PAYPAL_CLIENT_SECRET="YOUR_SANDBOX_CLIENT_SECRET"
$env:PAYPAL_ENVIRONMENT="SANDBOX"
$env:PAYPAL_CURRENCY="USD"
```

### macOS/Linux

```bash
export DB_URL='jdbc:mysql://localhost:3306/ecommerce_db'
export DB_USERNAME='root'
export DB_PASSWORD='YOUR_MYSQL_PASSWORD'
export JWT_SECRET='replace-this-with-a-long-random-secret-at-least-32-bytes'
export PAYPAL_CLIENT_ID='YOUR_SANDBOX_CLIENT_ID'
export PAYPAL_CLIENT_SECRET='YOUR_SANDBOX_CLIENT_SECRET'
export PAYPAL_ENVIRONMENT='SANDBOX'
export PAYPAL_CURRENCY='USD'
```

`.env.example` lists all supported settings. Spring Boot does not automatically read `.env`; set these variables in your IDE/run configuration or shell.

## 3. Start the API

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

macOS/Linux:

```bash
./mvnw spring-boot:run
```

Default URL: `http://localhost:8080`

## 4. Authentication

### Register

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "name": "Test User",
  "email": "user@example.com",
  "password": "password123"
}
```

### Login

```http
POST /api/auth/login
```

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

Use the returned token on protected routes:

```http
Authorization: Bearer YOUR_JWT_TOKEN
```

## 5. Admin product setup

New accounts are intentionally created as `USER`. For local development, promote one account directly in MySQL:

```sql
UPDATE users
SET role = 'ADMIN'
WHERE email = 'admin@example.com';
```

Login again after changing the role so the new JWT has the correct authority.

Create a product:

```http
POST /api/products
Authorization: Bearer ADMIN_JWT
Content-Type: application/json
```

```json
{
  "name": "Test Product",
  "description": "Sandbox test product",
  "brand": "Demo",
  "price": 10.00,
  "category": "Testing",
  "available": true,
  "quantity": 10
}
```

For PayPal testing, use a small value such as `10.00`. If `PAYPAL_CURRENCY=USD`, then `10.00` means **10 USD**, not INR.

### Create a product with an image

Use the same endpoint, but send `multipart/form-data` instead of JSON:

```http
POST /api/products
Authorization: Bearer ADMIN_JWT
Content-Type: multipart/form-data
```

In Postman choose **Body -> form-data** and add these keys:

| Key | Type | Example |
| --- | --- | --- |
| `name` | Text | `Gaming Mouse` |
| `description` | Text | `Wireless gaming mouse` |
| `brand` | Text | `Demo` |
| `price` | Text | `49.99` |
| `category` | Text | `Accessories` |
| `available` | Text | `true` |
| `quantity` | Text | `25` |
| `image` | **File** | choose a JPEG, PNG, or WEBP file |

Do **not** manually type the multipart `Content-Type` header in Postman; let Postman generate the boundary. The image limit is 5 MB by default.

Example response:

```json
{
  "id": 1,
  "name": "Gaming Mouse",
  "description": "Wireless gaming mouse",
  "brand": "Demo",
  "price": 49.99,
  "category": "Accessories",
  "available": true,
  "quantity": 25,
  "imageUrl": "/uploads/products/550e8400-e29b-41d4-a716-446655440000.jpg"
}
```

The browser/frontend can display it from:

```text
http://localhost:8080/uploads/products/550e8400-e29b-41d4-a716-446655440000.jpg
```

The database stores only `image_url`; the actual image file is stored under `uploads/products` by default. With `spring.jpa.hibernate.ddl-auto=update`, Hibernate adds the nullable `image_url` column automatically.

### Add or replace only a product image

If the product already exists, you do not need to resend all product fields:

```http
PUT /api/products/{id}/image
Authorization: Bearer ADMIN_JWT
Content-Type: multipart/form-data
```

Postman form-data:

```text
image = [File]
```

### Update product fields and optionally replace its image

```http
PUT /api/products/{id}
Authorization: Bearer ADMIN_JWT
Content-Type: multipart/form-data
```

Send the same text fields used for create. Add `image` as a File only when you want to replace the existing image. If `image` is omitted, the current image is retained. The existing JSON `PUT /api/products/{id}` endpoint also remains supported and retains the current image.

### Remove a product image

```http
DELETE /api/products/{id}/image
Authorization: Bearer ADMIN_JWT
```

The returned product will have:

```json
{
  "imageUrl": null
}
```

### Image configuration

The defaults can be changed through environment variables:

```text
PRODUCT_IMAGE_DIR=uploads/products
PRODUCT_IMAGE_MAX_BYTES=5242880
PRODUCT_IMAGE_MAX_FILE_SIZE=5MB
PRODUCT_IMAGE_MAX_REQUEST_SIZE=6MB
```

For a real deployed ecommerce system, local disk should eventually be replaced by object storage such as Amazon S3, Cloudinary, or another persistent media service. Local disk is appropriate for your current development phase.

## 6. Correct cart -> order -> PayPal flow

### Add product to cart

```http
POST /api/cart/items
```

```json
{
  "productId": 1,
  "quantity": 1
}
```

### Check cart

```http
GET /api/cart
```

### Create ecommerce order ONCE

```http
POST /api/orders
```

`POST /api/orders` creates an order and consumes the cart. To view orders after that use `GET`, not another `POST`.

```http
GET /api/orders
GET /api/orders/{orderId}
```

### Create/synchronize PayPal checkout

```http
POST /api/payments/{orderId}
```

Response example:

```json
{
  "orderId": 1,
  "paypalOrderId": "...",
  "status": "PAYER_ACTION_REQUIRED",
  "approvalUrl": "https://www.sandbox.paypal.com/..."
}
```

Open `approvalUrl` and sign in using a **PayPal Sandbox Personal buyer account**.

### Check PayPal status

```http
GET /api/payments/{orderId}/status
```

Before approval you normally see `CREATED` / `PAYER_ACTION_REQUIRED`; after approval you should see `APPROVED`.

### Capture

Only after PayPal approval:

```http
POST /api/payments/capture/{orderId}
```

Expected result:

```text
Payment successful. Order is now PAID.
```

Verify:

```http
GET /api/orders/{orderId}
```

Expected local states include:

```json
{
  "status": "PAID",
  "paymentStatus": "COMPLETED"
}
```

## Payment retry behavior

The project now keeps PayPal idempotency keys in the order row.

- Repeating create-payment does not intentionally create a new PayPal order when one is active.
- Repeating capture after a network problem reuses the same capture request ID.
- Capture first retrieves the provider order. If PayPal already says `COMPLETED`, the backend reconciles the local order to `PAID` instead of trying to charge again.
- If a capture outcome is unknown, inventory may remain reserved while the payment is `CAPTURING`. Retry capture/status instead of creating another order.

## Cancelling

Before a PayPal payment exists:

```http
POST /api/orders/{orderId}/cancel
```

When a PayPal order already exists:

```http
POST /api/payments/{orderId}/cancel
```

The payment cancellation route first checks PayPal. It refuses cancellation if PayPal already completed the payment.
This endpoint cancels the ecommerce order and prevents this backend from capturing it; it does not issue a PayPal refund or void an already captured payment.

## Important HTTP errors

- `400` - invalid input, empty cart, unavailable/insufficient stock
- `401` - missing/invalid JWT
- `403` - authenticated but wrong role
- `404` - product/cart/order not found
- `409` - invalid order/payment state or concurrency conflict
- `502` - PayPal/provider communication or account mismatch problem
- `500` - unexpected backend bug only

## Old PayPal seller account orders

A PayPal order ID belongs to the seller/app credentials that created it. If you change to a different PayPal Sandbox seller, old PayPal order IDs should not be expected to work with the new credentials. For development, reset old test orders and create fresh ones.

Development reset script:

```text
sql/reset_test_orders.sql
```

## Tests

```bash
./mvnw test
```

Tests use an in-memory H2 database and dummy PayPal configuration; they do not perform real PayPal payments.

## Production notes

This version is substantially safer for development, but before a real production launch you should still add:

- PayPal webhook verification and reconciliation
- database migrations with Flyway/Liquibase (`ddl-auto=validate` in production)
- structured application logging
- rate limiting / abuse controls
- refresh-token strategy if long sessions are required
- monitoring/alerting
- real deployment HTTPS URLs for PayPal return/cancel endpoints
- refund/fulfillment/shipping logic as required by the business
