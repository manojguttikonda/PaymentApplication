# Mini Digital Banking Payment Application

Welcome to the **Apex Digital Banking Payments Portal**. This is a complete, production-aware, locally runnable full-stack application simulating a digital banking workspace. Users can lookup verified account records, execute idempotent payment transfers between accounts, and view immediate transaction logs in a modern, single-page application.

---

## 1. Project Overview
This application simulates a mini payment application for a digital banking platform. It allows:
- **Account Lookup**: Retrieving verified digital banking account profiles.
- **Idempotent Payment Transfer**: Executing atomic transfers between two accounts with a custom Request ID (UUID) acting as an idempotency key to prevent double charging.
- **Transaction Ledgers**: Color-coded, responsive historical payment log queryable per account.

It is designed for local development and verification, integrating Spring Boot, Angular, Oracle-style H2 SQL, Terraform, and LocalStack.

---

## 2. Architecture Summary
The application follows a standard multi-tiered architecture:
- **Client (Frontend)**: Angular 17 Single Page Application running in a lightweight Nginx container proxying backend API requests.
- **Server (Backend)**: Java 17 + Spring Boot 3.x API implementing business validation, transaction handling, and idempotency tracking.
- **Database (Persistence)**: H2 Database in Oracle Compatibility Mode executing schema scripts using pure Oracle DDL syntax.
- **Infrastructure**: LocalStack mock AWS emulator provisioning S3 buckets, ECS clusters, and SSM parameters.

For detailed system visuals and control loops, see:
- [System Architecture](file:///Users/harikrishnareddyregalla/Desktop/Payment%20Application/system-design/architecture-diagram.md)
- [Payment Transaction Sequence Flow](file:///Users/harikrishnareddyregalla/Desktop/Payment%20Application/system-design/sequence-diagram.md)

---

## 3. Prerequisites
Ensure you have the following installed locally:
- **Java 17** (OpenJDK)
- **Node.js 20+** and **npm**
- **Docker Desktop**
- **Terraform** (>= 1.5.0)
- **LocalStack CLI** (Optional, for AWS verification)
- **GNU Make**

---

## 4. Quick Start
Follow these step-by-step instructions to boot the ecosystem:

1. **Clone the Repository** and navigate to the project directory:
   ```bash
   git clone https://github.com/manojguttikonda/PaymentApplication.git
   cd PaymentApplication
   ```
2. **Build Backend & Frontend**:
   ```bash
   make build
   ```
3. **Deploy the Infrastructure & Containers**:
   ```bash
   make deploy
   ```
4. **Access the Portal**:
   - **Angular Web Portal**: [http://localhost:4200](http://localhost:4200)
   - **Spring Boot REST API**: [http://localhost:8080](http://localhost:8080)
   - **H2 Database Console**: [http://localhost:8080/h2-console](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:mem:paymentsdb;MODE=Oracle`, Username: `sa`, Password: `[blank]`)
   - **LocalStack Mock AWS Endpoint**: [http://localhost:4566](http://localhost:4566)
5. **Teardown the Portal**:
   ```bash
   make teardown
   ```

---

## 5. Makefile Commands

| Command | Action |
| :--- | :--- |
| `make build` | Compiles the backend Java JAR (skipping tests) and compiles the Angular frontend packages. |
| `make test` | Executes backend JUnit Mockito tests and verifies frontend compilation checks. |
| `make deploy` | Launches localstack, backend, and frontend containers in the background, initializes Terraform, and applies infrastructure mocks. |
| `make teardown` | Shuts down Docker Compose containers, removes networks/volumes, and destroys Terraform-provisioned infrastructure. |

---

## 6. Running Tests

### Automated Tests
To run the automated tests validating the business rules, validations, and endpoints:
```bash
make test
```
This executes:
- **Backend Unit & Integration Tests**: 13 unit tests (`PaymentServiceTest`) and integration tests (`PaymentControllerIntegrationTest`) covering business rule validations, idempotency check, database updates, and endpoint constraints.
- **Frontend Compilation Checks**: Validates typescript builds using `tsc --noEmit` check.

### Manual API & DB Verification (Local CLI)
If running the application locally, you can verify the business rules and database state using these copy-pasteable `curl` commands:

1. **Verify seeded accounts in DB (Look up Account 1001)**:
   ```bash
   curl -s http://localhost:8080/api/accounts/1001
   # Expected Output: {"accountId":1001,"accountName":"Alice Savings","currencyCode":"CAD","availableBalance":5000.00}
   ```

2. **Execute a successful transfer of $100.00 CAD (Alice -> Bob)**:
   ```bash
   curl -i -X POST -H "Content-Type: application/json" -d '{"requestId": "test-req-001", "sourceAccountId": 1001, "destinationAccountId": 1002, "amount": 100.00, "currencyCode": "CAD"}' http://localhost:8080/api/payments
   # Expected Output: {"paymentId":1,"requestId":"test-req-001","status":"SUCCESS","errorMessage":null}
   ```

3. **Verify account balance mutation in DB**:
   ```bash
   curl -s http://localhost:8080/api/accounts/1001
   # Expected Output: {"accountId":1001,"availableBalance":4900.00,...}
   ```

4. **Verify Idempotency Guarantee (Re-submit duplicate transaction with same request ID)**:
   ```bash
   curl -i -X POST -H "Content-Type: application/json" -d '{"requestId": "test-req-001", "sourceAccountId": 1001, "destinationAccountId": 1002, "amount": 100.00, "currencyCode": "CAD"}' http://localhost:8080/api/payments
   # Expected Output: {"paymentId":1,"requestId":"test-req-001","status":"SUCCESS","errorMessage":null}
   # (And Alice's balance remains $4900.00 — no double debit occurs)
   ```

5. **Verify Rejection: Insufficient Funds (Alice tries to send $9999.00)**:
   ```bash
   curl -i -X POST -H "Content-Type: application/json" -d '{"requestId": "test-req-002", "sourceAccountId": 1001, "destinationAccountId": 1002, "amount": 9999.00, "currencyCode": "CAD"}' http://localhost:8080/api/payments
   # Expected Output: {"paymentId":2,"requestId":"test-req-002","status":"REJECTED","errorMessage":"Insufficient funds"}
   ```

6. **Verify Rejection: Currency Mismatch (Alice tries to send USD instead of CAD)**:
   ```bash
   curl -i -X POST -H "Content-Type: application/json" -d '{"requestId": "test-req-003", "sourceAccountId": 1001, "destinationAccountId": 1002, "amount": 50.00, "currencyCode": "USD"}' http://localhost:8080/api/payments
   # Expected Output: {"paymentId":3,"requestId":"test-req-003","status":"REJECTED","errorMessage":"Currency mismatch"}
   ```

7. **Verify Transaction Ledger Query (Load History for Account 1001)**:
   ```bash
   curl -s http://localhost:8080/api/accounts/1001/payments
   ```

---

## 7. API Reference

### 1. Lookup Account
* **Method**: `GET`
* **Path**: `/api/accounts/{accountId}`
* **Response Body (`AccountDto`)**:
  ```json
  {
    "accountId": 1001,
    "accountName": "Alice Savings",
    "currencyCode": "CAD",
    "availableBalance": 5000.00
  }
  ```

### 2. Submit Payment
* **Method**: `POST`
* **Path**: `/api/payments`
* **Request Body (`PaymentRequestDto`)**:
  ```json
  {
    "requestId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
    "sourceAccountId": 1001,
    "destinationAccountId": 1002,
    "amount": 250.00,
    "currencyCode": "CAD"
  }
  ```
* **Response Body (`PaymentResponseDto`)**:
  ```json
  {
    "paymentId": 1,
    "requestId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
    "status": "SUCCESS",
    "errorMessage": null
  }
  ```

### 3. Account Payment History
* **Method**: `GET`
* **Path**: `/api/accounts/{accountId}/payments`
* **Response Body (`List<PaymentRecordDto>`)**:
  ```json
  [
    {
      "paymentId": 1,
      "requestId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
      "sourceAccountId": 1001,
      "destinationAccountId": 1002,
      "amount": 250.00,
      "currencyCode": "CAD",
      "status": "SUCCESS",
      "errorMessage": null,
      "createdTs": "2026-06-03T11:02:30.021"
    }
  ]
  ```

---

## 8. Version Management
The file `VERSION` located in the root directory acts as the single source of truth for the project version.
- **Spring Boot App**: Injects version via Maven resource filtering at build time, accessible through `app.version` property.
- **Angular App**: Reads it dynamically on build via the `set-env.js` node generator script, populating the environment configuration files.
- **Makefile**: Parses it into the `VERSION` variable.
- **GitHub Actions**: Reads the `VERSION` file for build verification and tagging.

For any pull request introducing a meaningful change, ensure you bump the version string in `VERSION` following SemVer (e.g. `1.0.0` -> `1.1.0`).

---

## 9. LocalStack / Terraform AWS Simulation
The project provisions simulated AWS components under `infra/` folder.
- **SSM Parameter Store**: Stores the Database connection URL `/banking/database/url`.
- **S3 Bucket**: Mocked static web bucket `apex-banking-static-web`.
- **ECS Cluster**: Simulated cluster container target `banking-payment-cluster`.

To verify provisioned mocks in LocalStack using the AWS CLI:
```bash
# Query database URL from SSM parameter store
aws --endpoint-url=http://localhost:4566 ssm get-parameter --name "/banking/database/url"

# List provisioned S3 buckets
aws --endpoint-url=http://localhost:4566 s3 ls
```

---

## 10. Known Limitations
- **In-Memory H2 DB**: All account modifications, balances, and payment records reset on backend restart.
- **Local AWS Simulation Only**: No live AWS credentials or connections are initialized.
- **No Client Authentication**: No login or JWT validation is implemented. All endpoints are open.

---

## 11. Future Improvements
- **Authentication**: Implementing OAuth2 / OIDC authentication flow for portal access.
- **Real Oracle DB**: Migrating persistence layer from H2 simulation to a containerized Oracle Express Database.
- **Rate Limiting**: Integrating Spring Cloud Gateway or Bucket4j for request rate control.
- **Audit Trails**: Storing detailed payload records for security auditing.
