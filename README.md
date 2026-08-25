# Mini Payment Gateway & Transaction Ledger

Simulated fintech payment platform built as a **modular Spring Boot monolith**.  
There is **no real money**, **no bank/UPI integration**, and **no real payment provider** — the goal is to demonstrate solid backend and fintech engineering fundamentals.

> Intended local folder on Windows: `C:\IDFC_Bank_Project` (clone or copy this repository there).

---

## Project Overview

Customers hold INR accounts, pay merchants through an idempotent payment API, and the system:

- Moves money atomically (`@Transactional`)
- Writes a **double-entry ledger** (DEBIT = CREDIT)
- Supports **full and partial refunds**
- Protects against double-charge via **idempotency keys**
- Secures APIs with **JWT + role-based access**
- Offers a simple **reconciliation** view against a mocked external feed

---

## Features

- JWT authentication (BCrypt password hashing)
- Role-based authorization (`CUSTOMER`, `MERCHANT`, `ADMIN`)
- Ownership checks from the security context (not URL trust)
- Payment processing with pessimistic account locking
- Idempotent payments + conflict detection for reused keys
- Double-entry ledger (auditable history)
- Full / partial refunds with reversing ledger entries
- Simulated reconciliation (matched / mismatch / missing)
- Spring Boot integration tests for core business scenarios
- Swagger / OpenAPI UI for live API demos

---

## Architecture

```
Client (Swagger / curl)
        │
        ▼
┌───────────────────┐
│   Controllers     │  thin REST layer + validation
└─────────┬─────────┘
          ▼
┌───────────────────┐
│    Services       │  payment, refund, ledger, reconciliation, auth
└─────────┬─────────┘
          ▼
┌───────────────────┐
│   Repositories    │  Spring Data JPA
└─────────┬─────────┘
          ▼
┌───────────────────┐
│      MySQL        │  users, accounts, merchants, transactions,
│                   │  ledger_entries, refunds
└───────────────────┘
```

Package layout: `com.example.paymentgateway` → `config`, `controller`, `dto`, `entity`, `repository`, `service`, `security`, `exception`, `util`.

---

## Database Schema (ER)

```
users 1──1 accounts          (customers & merchants each get an account)
users 1──1 merchants         (merchant profile points at its account)
accounts 1──* transactions   (as customer_account / merchant_account)
transactions 1──* ledger_entries
transactions 1──* refunds    (original payment)
refunds 1──1 transactions    (refund movement row)
```

Money columns use `DECIMAL(19,2)` / Java `BigDecimal` — never `float`/`double`.

---

## API Documentation (Swagger)

1. Start the application
2. Open [http://localhost:38451/swagger-ui.html](http://localhost:38451/swagger-ui.html)
3. Register or login via `/api/auth/*`
4. Click **Authorize** and paste: `Bearer <accessToken>`
5. Call payment / refund / reconciliation endpoints

---

## Setup

### 1. Create MySQL database

```sql
CREATE DATABASE payment_gateway CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'payment_app'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON payment_gateway.* TO 'payment_app'@'localhost';
FLUSH PRIVILEGES;
```

### 2. Configure credentials

Copy the example file and edit, **or** export environment variables:

```bash
# Windows PowerShell example
$env:DB_URL="jdbc:mysql://localhost:3306/payment_gateway?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="payment_app"
$env:DB_PASSWORD="your_password"
$env:JWT_SECRET="change-me-to-a-long-random-secret-at-least-32-chars"
```

Example file (no real secrets): `src/main/resources/application-example.properties`

### 3. Run with Maven

```bash
mvn spring-boot:run
```

Default port: **38451**

### 4. Access Swagger → register/login → use JWT → test APIs

---

## Example Payment Flow

### Register customer

```http
POST /api/auth/register
{
  "name": "Rijul Dutta",
  "email": "rijul@example.com",
  "password": "password123",
  "role": "CUSTOMER"
}
```

Opening balance: **₹25,000**

### Register merchant

```http
POST /api/auth/register
{
  "name": "ABC Electronics",
  "email": "abc@example.com",
  "password": "password123",
  "role": "MERCHANT",
  "merchantCategory": "Electronics"
}
```

Opening balance: **₹10,000** — note the returned merchant user id, then call `GET /api/merchant/profile` (as merchant) to get `merchantId`.

### Pay (as customer)

```http
POST /api/payments
Authorization: Bearer <customer-jwt>
{
  "merchantId": 1,
  "amount": 1000.00,
  "currency": "INR",
  "idempotencyKey": "PAY-ABC-123"
}
```

Result:

- Customer **₹24,000**
- Merchant **₹11,000**
- Ledger: Customer `DEBIT` ₹1,000 + Merchant `CREDIT` ₹1,000

Replay the same body → same transaction, **no second charge**.

### Partial refund

```http
POST /api/refunds
{
  "transactionId": "TXN...",
  "amount": 500.00
}
```

### Reconciliation (admin)

```http
GET /api/admin/reconciliation
```

Returns matched / amount mismatch / missing internal / missing external counts against a **simulated** external feed.

---

## Roles & Endpoints

| Role | Capabilities |
|------|----------------|
| CUSTOMER | profile, account, payments, own transactions, refunds |
| MERCHANT | profile, received transactions, summary |
| ADMIN | users, merchants, all transactions, reconciliation, summary |

Important security rule: customer data is always scoped from the JWT — changing an ID in the URL cannot access another user's finances.

---

## Testing

```bash
mvn test
```

Covered scenarios (Spring Boot Test + MockMvc + H2):

1. Successful payment + ledger balance
2. Insufficient balance (FAILED, no money movement)
3. Idempotent replay
4. Idempotency key conflict (different amount)
5. Mid-flight failure → full rollback
6. Refund + audit trail retained
7. Invalid / oversize partial refund
8. Cross-customer authorization isolation

---

## Configuration Variables

| Variable | Purpose |
|----------|---------|
| `DB_URL` | JDBC URL |
| `DB_USERNAME` | MySQL user |
| `DB_PASSWORD` | MySQL password |
| `JWT_SECRET` | Signing secret (32+ bytes) |
| `JWT_EXPIRATION_MS` | Token TTL |
| `SERVER_PORT` | HTTP port (default `38451`) |

Never commit real passwords or JWT secrets.

---

## Future Extensions (not implemented)

- Fraud detection rules
- Kafka / event-driven settlement
- Redis caching
- Microservices split
- Cloud deployment
- Real payment-provider adapters
- Advanced analytics dashboards

---

## Tech Stack

Java 21 · Spring Boot 3 · Spring Web · Spring Data JPA / Hibernate · MySQL · Spring Security · JWT · BCrypt · REST/JSON · Spring Boot Test · springdoc OpenAPI · Maven
