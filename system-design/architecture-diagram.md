# Architecture Diagram

This diagram visualizes the communication flow between the browser client, Angular front-end, Spring Boot backend API, H2 database, and LocalStack simulated AWS infrastructure.

```mermaid
graph TD
    User([Browser User]) -->|HTTP Port 4200| Frontend[Angular 17 SPA]
    Frontend -->|REST API Port 8080| Backend[Spring Boot API]
    Backend -->|JDBC| DB[(H2 Database Oracle Mode)]
    Backend -->|AWS SDK Port 4566| LocalStack[LocalStack Mock AWS]

    subgraph AWS simulated on LocalStack
        LocalStack --> SSM[SSM Parameter Store]
        LocalStack --> S3[S3 Static Hosting]
        LocalStack --> ECS[ECS Cluster Cluster]
    end
```
