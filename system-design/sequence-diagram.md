# Payment Flow Sequence Diagrams

The following sequence diagrams illustrate the happy path and the insufficient funds rejection path when submitting payments via `POST /api/payments`.

## Happy Path (Success)

```mermaid
sequenceDiagram
    autonumber
    actor User as Angular UI Client
    participant Controller as PaymentController
    participant Service as PaymentService
    participant DB as H2 Database

    User->>Controller: POST /api/payments (valid payload + unique requestId)
    Controller->>Service: submitPayment(dto)
    
    Service->>DB: Check if requestId already exists (idempotency check)
    DB-->>Service: Return Optional.empty()
    
    Service->>DB: Fetch source & destination accounts
    DB-->>Service: Return both accounts (exists)
    
    Note over Service: Validate balance and currency. All validations pass.
    
    rect rgb(10, 50, 10)
        Service->>DB: Save PaymentRequest (idempotency key)
        Service->>DB: Deduct amount from source, add to destination
        Service->>DB: Save PaymentRecord (status = SUCCESS)
    end
    DB-->>Service: Confirm updates and return record
    Service-->>Controller: Return PaymentResponseDto (status = SUCCESS)
    Controller-->>User: HTTP 200 OK (PaymentResponseDto)
```

## Rejection Path (Insufficient Funds)

```mermaid
sequenceDiagram
    autonumber
    actor User as Angular UI Client
    participant Controller as PaymentController
    participant Service as PaymentService
    participant DB as H2 Database

    User->>Controller: POST /api/payments (amount > balance)
    Controller->>Service: submitPayment(dto)
    
    Service->>DB: Check if requestId already exists (idempotency check)
    DB-->>Service: Return Optional.empty()
    
    Service->>DB: Fetch source & destination accounts
    DB-->>Service: Return both accounts (exists)
    
    Note over Service: Validate balance: source balance (50.00) < amount (100.00)
    
    rect rgb(50, 10, 10)
        Service->>DB: Save PaymentRecord (status = REJECTED, errorMessage = "Insufficient funds")
    end
    DB-->>Service: Confirm updates and return record
    Service-->>Controller: Return PaymentResponseDto (status = REJECTED, message)
    Controller-->>User: HTTP 200 OK (PaymentResponseDto with status=REJECTED)
```
