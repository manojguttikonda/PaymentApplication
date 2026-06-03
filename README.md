# Apex Digital Bank: Mini Payment Application

Welcome to the **Apex Digital Bank Payments Portal**. This is a complete, production-aware, locally runnable full-stack application simulating a digital banking workspace. Users can load funds into accounts, execute idempotent payment transfers between accounts, and view immediate transaction history.

---

## 🛠️ Technology Stack

- **Backend**: Java 17 + Spring Boot 3.x (Spring Data JPA, validation, REST).
- **Frontend**: Angular 17+ (standalone components, reactive forms, routing).
- **Database**: H2 Database configured in **Oracle compatibility mode** to support Oracle-style SQL data types (`VARCHAR2`, `NUMBER`) and custom constraint identifiers.
- **Infrastructure**: Terraform + LocalStack (simulates AWS S3 receipt storage and SQS event notifications entirely locally).
- **Orchestration**: Docker + Docker Compose + GNU Makefile.
- **CI/CD**: GitHub Actions (lint, test, build verification for backend, frontend, and infrastructure).

---

## 🏗️ Architecture Blueprint

```mermaid
graph TD
    A[Angular 17 Client: Port 4200] -->|HTTPS REST| B[Spring Boot API: Port 8080]
    B -->|JPA / SQL| C[H2 Memory DB: Oracle Mode]
    B -->|SDK v2 PutObject| D[LocalStack S3 Bucket: Receipts]
    B -->|SDK v2 SendMessage| E[LocalStack SQS Queue: Events]
```

### Key Production-Grade Features
1. **API Idempotency Guarantee**: Every transfer includes an `Idempotency-Key` header/payload field. Double clicks or network retries targeting the same key return the original cached response directly without duplicate debits. Different parameters submitted with the same key throw an HTTP `409 Conflict`.
2. **Oracle Database Compatibility Mode**: Tables (`ACCOUNTS`, `PAYMENTS`) and indexes are provisioned via traditional schema scripts using Oracle database types.
3. **Resilient LocalStack Bootstrapping**: The backend auto-verifies and bootstraps SQS queues and S3 buckets on startup if they don't exist, preventing startup race conditions with Docker Compose.

---

## 🚀 Getting Started

### Prerequisites
Make sure you have the following installed on your machine:
- Docker and Docker Compose
- Java 17 + Maven (if running/testing backend outside Docker)
- Node.js 20 + npm (if running/testing frontend outside Docker)

### Local Deployment
To deploy the entire ecosystem (LocalStack, H2, Spring Boot, and Angular) with a single command:

```bash
make deploy
```

Once up and running:
* **Frontend Portal**: [http://localhost:4200](http://localhost:4200)
* **Backend REST API**: [http://localhost:8080](http://localhost:8080)
* **H2 Database Console**: [http://localhost:8080/h2-console](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:mem:paymentdb`, User: `sa`, Password: `[blank]`)
* **LocalStack Edge Endpoint**: [http://localhost:4566](http://localhost:4566)

To review running logs:
```bash
make logs
```

To tear down the environment (including Docker volumes):
```bash
make teardown
```

---

## 🧪 Testing

### Running Tests Locally
To execute the backend unit tests validating the transaction service, validations, and idempotency logic:

```bash
make test
```

---

## 🕹️ Manual Verification Scenario

1. Open [http://localhost:4200](http://localhost:4200) in your browser.
2. Select **Load Funds** from the navbar, select an account (e.g. John Doe), input `$500`, and click **Complete Deposit**. You will be redirected to the dashboard, and see the updated balance.
3. Select **Transfer** from the navbar:
   - Choose John Doe (`111111`) as the Source Account.
   - Type Jane Smith's account number `222222` as the Destination.
   - Enter `$150.00` as the Amount.
   - Keep the generated **Idempotency Key** unchanged.
   - Click **Authorize Transfer**.
4. You will see a green success receipt message!
5. On the success screen, click **Re-submit Same Request (Test Idempotency)**. The API will immediately return the cached receipt, showing the transaction ID remains unchanged, and John Doe is NOT debited a second time.
6. Click **New Transaction**, keep the same inputs but click the refresh icon next to the Idempotency Key to generate a new key, and submit. The transfer completes, and Jane Smith's balance increases.
7. Verify AWS events in LocalStack by checking SQS or S3 files if you have the AWS CLI configured:
   ```bash
   # Check SQS events
   aws --endpoint-url=http://localhost:4566 sqs receive-message --queue-url=http://localhost:4566/000000000000/payment-notifications
   
   # List S3 receipts
   aws --endpoint-url=http://localhost:4566 s3 ls s3://banking-payment-receipts/
   ```
