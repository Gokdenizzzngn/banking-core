# Banking Core

![CI](https://github.com/gokdenizzzngn/banking-core/actions/workflows/ci.yml/badge.svg?branch=main)

My project is a banking API. It lets users open accounts, deposit money 
and send money.

## Features

- Transfers run in a single transaction, so the balance is always correct.
- Idempotency keys prevent duplicate transfers.
- Amounts with more than two decimals are rejected.
- The database schema is managed with Flyway.

## How to run

I use Docker so that anyone can run the project with one command.

1. Copy `.env.example` to `.env`
2. Start the project:

```bash
docker compose up -d --build
```

3. The API runs at `http://localhost:8080`

## Tech stack

- Java 25, Spring Boot 4
- PostgreSQL 18, Flyway
- Docker, Docker Compose
- JUnit 5

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/v1/accounts` | Open an account |
| GET | `/api/v1/accounts/{accountNumber}` | Get an account |
| POST | `/api/v1/accounts/{accountNumber}/deposits` | Deposit money |
| POST | `/api/v1/accounts/{accountNumber}/withdrawals` | Withdraw money |
| POST | `/api/v1/transfers` | Send money |

### Example: send money

```http
POST /api/v1/transfers
Idempotency-Key: 7b1f0c52-3a5e-4f0e-9d53-2f6c1f1f8a11
Content-Type: application/json

{
  "senderAccountNumber": "TR100",
  "receiverAccountNumber": "TR200",
  "amount": 25.50
}
```

If the same request is sent twice, the money is sent only once.

### Errors

| Status | Meaning |
|---|---|
| 400 | The request is not valid |
| 404 | The account does not exist|
| 409 | Insufficient funds, duplicate account, or reused idempotency key |

## Testing

I wrote unit and integration tests. The integration tests use a real PostgreSQL database.