# AutoXpress Business Management System

Web application for AutoXpress Uganda Limited (Kisenyi, Kampala), a company that imports new and used tyres and spare parts, sells to individuals and organizations on cash or credit, and runs a tire clinic. The system replaces handwritten books with one central database, a browser interface for staff and a REST API.

**Stack:** Java 21, Spring Boot 3.5, Spring Web, Thymeleaf, Spring Security, Spring Data JPA (Hibernate), Jakarta Bean Validation, MySQL 8, Maven, Bootstrap 5, Chart.js, Swagger (springdoc), JUnit 5 and Mockito.

---

## 1. Architecture

```
Browser pages (Thymeleaf)          REST clients (Swagger UI)
        |  HTML forms                      |  JSON
        v                                  v
  Page controller (web)            REST controller (controller)
        \                                  /
         `------------>  Service  <-------'     business rules, @Transactional
                            |
                       Repository               Spring Data JPA
                            |
                          MySQL
```

The browser pages and the REST API share the same services, so every business rule is written once.

| Layer | Package | Responsibility |
|---|---|---|
| Entity | `com.autoxpress.entity` | Classes mapped to tables, plus the enums |
| Repository | `com.autoxpress.repository` | Database access (derived queries and `@Query` with `@Param`) |
| Service | `com.autoxpress.service` | All business rules and transactions |
| REST controller | `com.autoxpress.controller` | JSON endpoints under `/api` |
| Page controller | `com.autoxpress.web` | Thymeleaf pages: forms, redirects, flash messages |
| DTO | `com.autoxpress.dto` | Request and response shapes, with validation annotations |
| Exception | `com.autoxpress.exception` | Business exceptions and the REST error handler |
| Config | `com.autoxpress.config` | Security, first admin account, Swagger |

Rules followed throughout: controllers never contain business logic, money is always `BigDecimal` (`DECIMAL(15,2)`), stock changes only through `InventoryService`, and no Lombok is used.

### Project structure

```
autoxpress-backend/
|-- pom.xml
|-- README.md
`-- src/
    |-- main/
    |   |-- java/com/autoxpress/
    |   |   |-- AutoXpressApplication.java
    |   |   |-- config/        SecurityConfig, AdminInitializer, OpenApiConfig
    |   |   |-- controller/    11 REST controllers
    |   |   |-- web/           page controllers for the browser UI
    |   |   |-- dto/
    |   |   |-- entity/        14 entities + enums
    |   |   |-- exception/
    |   |   |-- repository/
    |   |   `-- service/
    |   `-- resources/
    |       |-- application.properties
    |       |-- templates/     Thymeleaf pages, fragments/, error/
    |       `-- static/        css/, js/
    `-- test/java/com/autoxpress/
```

---

## 2. Database design

14 tables, all in the database `autoxpress_db`.

| Table | Purpose |
|---|---|
| `app_users` | Login accounts: username, BCrypt password hash, role, active flag |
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
- Unique invoice numbers, batch numbers, job numbers, usernames and clinic service names.
- `NOT NULL` on required columns, and indexes on columns that are searched often.
- Money is stored as `DECIMAL(15,2)`; payment status is calculated, never stored.
- Product stock uses optimistic locking (`@Version`); sales and clinic jobs use row locks while payments are recorded.

---

## 3. Running the application

### Prerequisites

- JDK 21 (check with `java -version`)
- Maven 3.9 or newer (`mvn -version` must also show Java 21)
- MySQL 8 on port 3306, and MySQL Workbench (or any MySQL client)

### Step 1: Create the database

In MySQL Workbench, run:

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
spring.jpa.open-in-view=false
spring.jackson.deserialization.fail-on-unknown-properties=true

spring.thymeleaf.cache=false
spring.mvc.format.date=iso
springdoc.packages-to-scan=com.autoxpress.controller

# First administrator (created only when no user exists yet)
autoxpress.admin.username=admin
autoxpress.admin.password=${ADMIN_PASSWORD:}

server.servlet.session.timeout=30m

# Shown on the public home page (optional)
autoxpress.contact.phone=
autoxpress.contact.email=
autoxpress.contact.hours=
```

### Step 3: Set the passwords as environment variables

Never put real passwords in a file you share or commit. In PowerShell, in the same terminal that starts the app:

```
$env:DB_PASSWORD = "your-mysql-password"
$env:ADMIN_PASSWORD = "choose-a-strong-admin-password"
```

In IntelliJ, add the same two variables under Run > Edit Configurations > Environment variables.

### Step 4: Start

```
mvn spring-boot:run
```

Wait for `Started AutoXpressApplication`. On the first start, with an empty `app_users` table, the administrator `admin` is created from `ADMIN_PASSWORD`. If the variable is empty, no account is created and nobody can log in.

- Home page: `http://localhost:8080/`
- Login: `http://localhost:8080/login`
- Swagger UI (Admin only): `http://localhost:8080/swagger-ui.html`

### Step 5: Run the tests

```
mvn test
```

The tests include service unit tests (Mockito), page and REST controller tests, validation tests, security rule tests, and one repository test that uses MySQL (so `DB_PASSWORD` must be set). A `Connection timed out` while Maven downloads means a network problem; run the command again.

---

## 4. Using the system

### Roles

| Role | Can do |
|---|---|
| ADMIN | Everything, including imports, user management and Swagger |
| STAFF | Daily work: sales, payments, credit, customers, inventory and the tire clinic (see `SecurityConfig` for the exact rules) |

An Admin creates Staff accounts on the Users page. Every user can change their own password on the Account page.

### Pages

| Page | Address | Purpose |
|---|---|---|
| Home | `/` | Public landing page |
| Login | `/login` | Sign in |
| Dashboard | `/dashboard` | Today's and monthly sales, stock, credit, clinic figures, recent sales, low stock, chart |
| Customers, Suppliers, Products | `/customers`, `/suppliers`, `/products` | Add, edit, search, filter |
| Imports | `/imports` | Register a batch with several products (stock increases) |
| Inventory | `/inventory` | Stock levels, low stock, movement history |
| Sales | `/sales` | Create a sale with several items; printable invoice |
| Payments, Credit | `/payments`, `/credit` | Record payments, see outstanding balances |
| Tire Clinic | `/clinic` | Jobs, services, status changes, payments |
| Reports | `/reports` | Sales, inventory, payments and clinic reports with date filters and print |
| Users | `/users` | Manage accounts (Admin) |
| Account | `/account/password` | Change your own password |

### Security

- Passwords are stored only as BCrypt hashes.
- Browser pages use form login with a session (30 minutes) and CSRF protection; logout is a POST.
- The REST API (`/api/**`) uses HTTP Basic with the same accounts and is stateless.
- Deactivated users cannot log in.
- Friendly error pages are shown for 403, 404 and 500 style errors; the REST API keeps returning JSON errors.

---

## 5. REST API reference

Base URL `http://localhost:8080`. All request and response bodies are JSON. Authenticate with HTTP Basic (username and password); in Swagger UI use the Authorize button. List endpoints accept the optional filters shown in the last column (if more than one filter is sent, the first one listed is used).

### Status codes

| Code | Meaning |
|---|---|
| 200 | OK |
| 201 | Created |
| 204 | Deleted, no body |
| 400 | Validation failed, malformed JSON, invalid value, or a business rule was broken |
| 401 | Not logged in or wrong credentials |
| 403 | Logged in but not allowed (for example Staff on an Admin-only endpoint) |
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
