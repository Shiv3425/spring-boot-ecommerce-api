# 🛒 E-Commerce Backend API

A secure RESTful E-Commerce backend built with **Spring Boot 4**, **Java 21**, **Spring Security**, **JWT**, **MySQL**, and **PayPal Sandbox**.

The application provides authentication, role-based authorization, product management, shopping cart, order processing, inventory management, and PayPal payment processing.

---

## 🚀 Features

### 🔐 Authentication & Security

- User registration and login
- BCrypt password hashing
- JWT-based authentication
- Stateless authentication
- Role-based authorization
- `USER` and `ADMIN` roles
- Protected API endpoints
- Global exception handling
- Configurable CORS

### 📦 Product Management

- Create products
- View products
- View product by ID
- Update products
- Soft-delete/archive products
- Product availability management
- Product stock management
- Input validation

Only administrators can:

- Create products
- Update products
- Archive products

Regular users can only view products.

### 🛒 Shopping Cart

- Add products to cart
- Update cart item quantity
- Remove cart items
- Clear cart
- Calculate cart total
- Validate product availability
- Validate available stock

Each user has their own cart.

### 📋 Order Management

- Create orders from cart
- View user's orders
- View individual orders
- Order ownership validation
- Order cancellation
- Order status tracking
- Order item snapshots
- Product price snapshot at purchase time

### 💳 PayPal Payments

- PayPal Sandbox integration
- Create PayPal orders
- Generate PayPal approval URL
- PayPal buyer approval
- Payment capture
- Payment status checking
- Payment idempotency
- Capture retry handling
- Payment reconciliation
- PayPal order ID stored with Ecommerce order

### 📦 Inventory Management

- Stock validation
- Inventory reservation
- Inventory release
- Inventory finalization
- Pessimistic database locking
- Protection against concurrent overselling

---

# 🏗️ Architecture

```text
                    ┌─────────────────────┐
                    │   Frontend / Client │
                    └──────────┬──────────┘
                               │
                               │ HTTP / JSON
                               ▼
                    ┌─────────────────────┐
                    │  Spring Boot REST   │
                    │        API          │
                    └──────────┬──────────┘
                               │
              ┌────────────────┼────────────────┐
              │                │                │
              ▼                ▼                ▼
        ┌───────────┐    ┌───────────┐    ┌────────────┐
        │ Security  │    │ Services  │    │Validation │
        │ JWT/RBAC  │    │  Layer    │    │           │
        └───────────┘    └─────┬─────┘    └────────────┘
                               │
                 ┌─────────────┴─────────────┐
                 │                           │
                 ▼                           ▼
          ┌─────────────┐             ┌─────────────┐
          │    MySQL    │             │   PayPal    │
          │  Database   │             │   Sandbox   │
          └─────────────┘             └─────────────┘