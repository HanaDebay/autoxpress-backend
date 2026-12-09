# AutoXpress Business Management System: Backend

REST API for AutoXpress Uganda Limited (Kisenyi, Kampala), a company that imports new and used tyres and spare parts, sells to individuals and organizations on cash or credit, and runs a tire clinic. The system replaces handwritten books with one central database.

**Stack:** Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), Jakarta Bean Validation, MySQL 8, Maven, JUnit 5 and Mockito.

---

## 1. Architecture

```
Front end (UI)
        |  JSON
        v
  Controller    receives the request, validates the DTO (@Valid), returns a status code
        |  DTO
        v
  Service       business rules, @Transactional, stock and money logic
        |  Entity
        v
  Repository    Spring Data JPA, parameter-bound queries
        |
        v
     MySQL
```

| Layer | Package | Responsibility |
|---|---|---|
| Entity | `com.autoxpress.entity` | Classes mapped to tables, plus the enums |
| Repository | `com.autoxpress.repository` | Database access (derived queries and `@Query` with `@Param`) |
| Service | `com.autoxpress.service` | All business rules and transactions |
| Controller | `com.autoxpress.controller` | HTTP endpoints only, no business logic |
| DTO | `com.autoxpress.dto` | Request and response shapes, with validation annotations |
| Exception | `com.autoxpress.exception` | Business exceptions and the global error handler |
| Config | `com.autoxpress.config` | Reserved for application and security configuration |

Rules followed throughout: controllers never contain business logic, entities are never returned from the API, money is always `BigDecimal` (`DECIMAL(15,2)` in MySQL), and no Lombok is used.

### Project structure

```
autoxpress-backend/
|-- pom.xml
|-- README.md
`-- src/
    |-- main/
    |   |-- java/com/autoxpress/
    |   |   |-- AutoXpressApplication.java
    |   |   |-- config/
    |   |   |-- controller/    11 controllers
    |   |   |-- dto/           request and response classes, ApiError
    |   |   |-- entity/        13 entities + enums
    |   |   |-- exception/     4 exceptions + GlobalExceptionHandler
    |   |   |-- repository/    one repository per entity (items use their parent)
    |   |   `-- service/       11 services
    |   `-- resources/application.properties
    `-- test/java/com/autoxpress/    automated tests
```

---

## 2. Database design

13 tables, all in the database `autoxpress_db`.

| Table | Purpose |
|---|---|
| `customers`, `suppliers` | People and companies |
| `products` | Catalogue and current stock (`quantity_in_stock`, `reorder_level`, `selling_price`) |
| `import_batches`, `import_batch_items` | Purchases; each batch keeps its own purchase cost |
| `stock_movements` | Audit trail of every stock change |
| `sales`, `sale_items` | Invoices and their lines (price copied at time of sale) |
| `payments` | One row per payment against a sale |
| `clinic_services` | The clinic's price list |
| `clinic_jobs`, `clinic_job_services` | Jobs and the services performed on them |
| `clinic_payments` | Clinic payments, kept separate from sales |

### Relationships

```
Customer 1---* Sale 1---* SaleItem *---1 Product
                 |                          | 1
                 1                          |
                 *                          *
              Payment                  StockMovement

Supplier 1---* ImportBatch 1---* ImportBatchItem *---1 Product

Customer 1---* ClinicJob 1---* ClinicJobService *---1 ClinicService
                    |
                    1
                    *
               ClinicPayment
```

Product and ImportBatch are many-to-many, resolved through `import_batch_items`.

### Integrity

- Primary keys and foreign keys on every table, so a record that still has history (a customer with sales, a product with stock movements) cannot be deleted.
- Unique invoice numbers, batch numbers, job numbers and clinic service names.
- `NOT NULL` on required columns, and indexes on columns that are searched often (names, dates, status).
- Money is stored as `DECIMAL(15,2)`.

---

## 3. Running the application

### Prerequisites

- JDK 21 (check with `java -version`)
- Maven 3.9 or newer (`mvn -version` must also show Java 21)
- MySQL 8 running on port 3306, and MySQL Workbench (or any MySQL client)

### Step 1: Create the database

In MySQL Workbench, connect to your local server and run:

```sql
CREATE DATABASE autoxpress_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```

The tables are created automatically the first time the application starts.

### Step 2: Configure `src/main/resources/application.properties`

```properties
spring.application.name=autoxpress-backend
server.port=8080

spring.datasource.url=jdbc:mysql://localhost:3306/autoxpress_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Africa/Kampala
spring.datasource.username=root
spring.datasource.password=${DB_PASSWORD:your_password_here}

# update = create any missing tables and columns on startup, never delete data
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.open-in-view=false

# A typo such as "sellingPrise" gives a clear 400 instead of being ignored
spring.jackson.deserialization.fail-on-unknown-properties=true
```

Do not commit a real password. Set it as an environment variable instead (PowerShell, in the same terminal that starts the app):

```
$env:DB_PASSWORD = "your-mysql-password"
```

### Step 3: Start

```
mvn spring-boot:run
```

Wait for `Started AutoXpressApplication`. The API is then available at `http://localhost:8080`.

### Step 4: Run the tests

```
mvn test
```

The tests include unit tests for the services (Mockito), web-layer tests for the controllers and the error handler, validation tests, and one repository test that uses MySQL (it rolls back, so it leaves no data). A `Connection timed out` while Maven downloads means a network problem; run the command again.

---

## 4. REST API reference

Base URL `http://localhost:8080`. All request and response bodies are JSON. List endpoints accept the optional filters shown in the last column (if more than one filter is sent, the first one listed is used).

### Status codes

| Code | Meaning |
|---|---|
| 200 | OK |
| 201 | Created |
| 204 | Deleted, no body |
| 400 | Validation failed, malformed JSON, invalid value, or a business rule was broken |
| 404 | Record or URL not found |
| 405 | Wrong HTTP method |
| 409 | Conflict: insufficient stock, duplicate, concurrent update, or a database constraint |
| 500 | Unexpected error (generic message; details are in the server log) |

Every error uses the same body: `timestamp`, `status`, `error`, `message`, `path` (and `fieldErrors` for validation errors).

### Endpoints

| Module | Endpoint | Methods | Filters / notes |
|---|---|---|---|
| Customers | `/api/customers` | GET, POST | `search`, `type` |
| | `/api/customers/{id}` | GET, PUT, DELETE | |
| Suppliers | `/api/suppliers` | GET, POST | `search` |
| | `/api/suppliers/{id}` | GET, PUT, DELETE | |
| Products | `/api/products` | GET, POST | `search`, `category` |
| | `/api/products/{id}` | GET, PUT, DELETE | |
| Imports | `/api/imports` | GET, POST | `supplierId` |
| | `/api/imports/{id}` | GET | |
| Inventory | `/api/inventory/stock` | GET | Available stock of every product |
| | `/api/inventory/low-stock` | GET | At or below the reorder level |
| | `/api/inventory/movements` | GET | `productId`, `type` |
| | `/api/inventory/adjustments` | POST | Manual stock correction |
| Sales | `/api/sales` | GET, POST | `customerId`, `paymentStatus` |
| | `/api/sales/{id}` | GET | Sale with its items |
| | `/api/sales/invoice/{invoiceNumber}` | GET | |
| | `/api/sales/recent` | GET | Latest sales |
| | `/api/sales/outstanding` | GET | Sales with a balance; `customerId` |
| Payments | `/api/payments` | GET, POST | `saleId` |
| | `/api/payments/{id}` | GET | |
| Clinic services | `/api/clinic/services` | GET, POST | `search` |
| | `/api/clinic/services/{id}` | GET, PUT, DELETE | |
| Clinic jobs | `/api/clinic/jobs` | GET, POST | `status`, `customerId`, `vehicle` |
| | `/api/clinic/jobs/{id}` | GET | |
| | `/api/clinic/jobs/number/{jobNumber}` | GET | |
| | `/api/clinic/jobs/{id}/services` | POST | Add a service to a job |
| | `/api/clinic/jobs/{jobId}/services/{jobServiceId}` | DELETE | Remove a service from a job |
| | `/api/clinic/jobs/{id}/status` | PUT | Change the job status |
| Clinic payments | `/api/clinic/payments` | GET, POST | `jobId` |
| Reports | `/api/reports/dashboard` | GET | |
| | `/api/reports/sales` | GET | `from`, `to` (yyyy-MM-dd) |
| | `/api/reports/inventory` | GET | |
| | `/api/reports/credit` | GET | |
| | `/api/reports/clinic` | GET | |

Imports, sales and payments are records of history: they can be created and read, but not edited or deleted.
