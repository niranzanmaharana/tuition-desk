# TuitionDesk Backend API

A Spring Boot REST API for managing student registrations, fee payments, and generating reports for a tuition management system.

## Table of Contents

- [Overview](#overview)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Project Structure](#project-structure)
- [Setup and Installation](#setup-and-installation)
- [Running the Application](#running-the-application)
- [API Documentation](#api-documentation)
- [Database Configuration](#database-configuration)
- [Testing](#testing)
- [Configuration](#configuration)
- [Troubleshooting](#troubleshooting)

## Overview

This is the backend service for the TuitionDesk. It provides RESTful APIs for:

- **Student Management**: Register, view, update, and manage student information
- **Fee Payment Management**: Record monthly fee payments with receipt generation
- **Reports**: Generate payment status and collection reports

The application uses MySQL for persistence. Configure connection settings in `src/main/resources/application.yml` (or via `DB_*` environment variables).

## Technology Stack

- **Java**: 17+
- **Spring Boot**: 4.1.2
- **Spring Data JPA**: For database operations
- **MySQL**: Relational database
- **Maven**: Build and dependency management
- **Lombok**: For reducing boilerplate code (optional)

## Prerequisites

Before you begin, ensure you have the following installed:

- **Java JDK 17 or higher**
  - Check installation: `java -version`
  - Check Java compiler: `javac -version`

- **Maven 3.6 or higher**
  - Check installation: `mvn -version`

- **IDE (Optional but recommended)**
  - IntelliJ IDEA
  - Eclipse
  - VS Code with Java extensions

## Project Structure

```
tuition-desk-api/
├── src/
│   ├── main/
│   │   ├── java/com/tuitiondesk/
│   │   │   ├── TuitionDeskApplication.java
│   │   │   ├── controller/
│   │   │   │   ├── StudentController.java
│   │   │   │   ├── FeePaymentController.java
│   │   │   │   └── ReportController.java
│   │   │   ├── service/
│   │   │   │   ├── StudentService.java
│   │   │   │   ├── FeePaymentService.java
│   │   │   │   └── ReportService.java
│   │   │   ├── repository/
│   │   │   │   ├── StudentRepository.java
│   │   │   │   └── FeePaymentRepository.java
│   │   │   ├── entity/
│   │   │   │   ├── Student.java
│   │   │   │   └── FeePayment.java
│   │   │   ├── dto/
│   │   │   │   ├── StudentDTO.java
│   │   │   │   ├── FeePaymentDTO.java
│   │   │   │   ├── PaymentStatusReportDTO.java
│   │   │   │   └── MonthlyCollectionReportDTO.java
│   │   │   └── exception/
│   │   │       └── GlobalExceptionHandler.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
└── pom.xml
```

## Setup and Installation

### 1. Clone or Navigate to the Project

```bash
cd tuition-desk-api
```

### 2. Build the Project

Using Maven:

```bash
mvn clean install
```

This will:

- Download all dependencies
- Compile the source code
- Run tests (if any)
- Package the application into a JAR file

### 3. Verify the Build

After successful build, you should see:

```
[INFO] BUILD SUCCESS
```

The JAR file will be created in `target/tuition-desk-api-1.0.0.jar`

## Running the Application

### Option 1: Using Maven (Recommended for Development)

```bash
mvn spring-boot:run
```

### Option 2: Using the JAR File

```bash
java -jar target/tuition-desk-api-1.0.0.jar
```

### Option 3: Using an IDE

1. Open the project in your IDE (IntelliJ IDEA, Eclipse, etc.)
2. Locate `TuitionDeskApplication.java`
3. Run the main method

### Verification

Once the application starts, you should see:

```
Started TuitionDeskApplication in X.XXX seconds
```

The API will be available at: **http://localhost:8080**

You can test the health by visiting: `http://localhost:8080/api/students` (should return an empty array)

## API Documentation

### Base URL

```
http://localhost:8080/api
```

### Student Endpoints

#### Get All Students

```http
GET /api/students
```

**Response**: `200 OK`

```json
[
  {
    "id": 1,
    "fullName": "John Doe",
    "dateOfBirth": "2010-05-15",
    "gender": "MALE",
    "parentName": "Jane Doe",
    "contactNumber": "+1234567890",
    "email": "parent@example.com",
    "address": "123 Main St",
    "classGrade": "Grade 5",
    "registrationDate": "2024-01-15",
    "status": "ACTIVE"
  }
]
```

#### Get Student by ID

```http
GET /api/students/{id}
```

**Response**: `200 OK`

#### Get Active Students Only

```http
GET /api/students/active
```

**Response**: `200 OK`

#### Register New Student

```http
POST /api/students
Content-Type: application/json
```

**Request Body**:

```json
{
  "fullName": "John Doe",
  "dateOfBirth": "2010-05-15",
  "gender": "MALE",
  "parentName": "Jane Doe",
  "contactNumber": "+1234567890",
  "email": "parent@example.com",
  "address": "123 Main St",
  "classGrade": "Grade 5"
}
```

**Response**: `201 Created` with the created student object

#### Update Student

```http
PUT /api/students/{id}
Content-Type: application/json
```

**Request Body**: Same as POST

**Response**: `200 OK` with updated student object

#### Delete Student (Soft Delete - Sets status to INACTIVE)

```http
DELETE /api/students/{id}
```

**Response**: `204 No Content`

---

### Fee Payment Endpoints

#### Get All Payments

```http
GET /api/fees
```

**Response**: `200 OK`

```json
[
  {
    "id": 1,
    "studentId": 1,
    "studentName": "John Doe",
    "amountPaid": 500.00,
    "paymentDate": "2024-01-15",
    "paymentMonth": "2024-01",
    "paymentYear": 2024,
    "paymentMethod": "CASH",
    "receiptNumber": "REC-2024-0001",
    "notes": "Monthly fee for January",
    "createdDate": "2024-01-15T10:30:00"
  }
]
```

#### Get Payment by ID

```http
GET /api/fees/{id}
```

**Response**: `200 OK`

#### Get Payments by Student

```http
GET /api/fees/student/{studentId}
```

**Response**: `200 OK`

#### Record New Payment

```http
POST /api/fees
Content-Type: application/json
```

**Request Body**:

```json
{
  "studentId": 1,
  "amountPaid": 500.00,
  "paymentDate": "2024-01-15",
  "paymentMonth": "2024-01",
  "paymentYear": 2024,
  "paymentMethod": "CASH",
  "notes": "Monthly fee for January"
}
```

**Response**: `201 Created` with the created payment object (includes auto-generated receipt number)

**Payment Methods**: `CASH`, `ONLINE`, `BANK_TRANSFER`

#### Update Payment

```http
PUT /api/fees/{id}
Content-Type: application/json
```

**Request Body**: Same as POST

**Response**: `200 OK`

#### Delete Payment

```http
DELETE /api/fees/{id}
```

**Response**: `204 No Content`

---

### Report Endpoints

#### Payment Status Report

```http
GET /api/reports/payment-status?month=2024-01&year=2024
```

**Query Parameters**:

- `month` (optional): Format `YYYY-MM` (e.g., "2024-01")
- `year` (optional): Year as integer

**Response**: `200 OK`

```json
[
  {
    "studentId": 1,
    "studentName": "John Doe",
    "classGrade": "Grade 5",
    "contactNumber": "+1234567890",
    "paymentStatus": "PAID",
    "amountPaid": 500.00,
    "paymentMonth": "2024-01"
  }
]
```

#### Monthly Collection Report

```http
GET /api/reports/monthly-collection?month=2024-01&year=2024
```

**Response**: `200 OK`

```json
{
  "paymentMonth": "2024-01",
  "paymentYear": 2024,
  "totalCollection": 1500.00,
  "paidCount": 3,
  "pendingCount": 2,
  "cashAmount": 1000.00,
  "onlineAmount": 300.00,
  "bankTransferAmount": 200.00
}
```

#### Student Payment History

```http
GET /api/reports/student-history/{studentId}
```

**Response**: `200 OK` - Array of fee payment objects

#### Financial Summary

```http
GET /api/reports/financial-summary?startDate=2024-01-01&endDate=2024-01-31
```

**Query Parameters**:

- `startDate` (required): Format `YYYY-MM-DD`
- `endDate` (required): Format `YYYY-MM-DD`

**Response**: `200 OK` - Similar to Monthly Collection Report

---

## Database Configuration

### H2 Database Console

The application uses H2 in-memory database. You can access the H2 console for database inspection:

1. Start the application
2. Navigate to: `http://localhost:8080/h2-console`
3. Use the following credentials:
   - **JDBC URL**: `jdbc:h2:mem:tuitiondb`
   - **Username**: `sa`
   - **Password**: (leave empty)

### Database Schema

#### Student Table

```sql
CREATE TABLE student (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(255) NOT NULL,
    date_of_birth DATE,
    gender VARCHAR(20),
    parent_name VARCHAR(255),
    contact_number VARCHAR(20),
    email VARCHAR(255),
    address TEXT,
    class_grade VARCHAR(50),
    registration_date DATE,
    status VARCHAR(20) DEFAULT 'ACTIVE'
);
```

#### Fee Payment Table

```sql
CREATE TABLE fee_payment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    amount_paid DECIMAL(10, 2) NOT NULL,
    payment_date DATE NOT NULL,
    payment_month VARCHAR(7),
    payment_year INT,
    payment_method VARCHAR(50),
    receipt_number VARCHAR(100) UNIQUE,
    notes TEXT,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES student(id)
);
```

### Switching to PostgreSQL/MySQL

To use a different database:

1. Update `pom.xml` to include the database driver:

   ```xml
   <!-- For PostgreSQL -->
   <dependency>
       <groupId>org.postgresql</groupId>
       <artifactId>postgresql</artifactId>
       <scope>runtime</scope>
   </dependency>
   ```

2. Update `application.properties`:

   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/tuitiondb
   spring.datasource.username=your_username
   spring.datasource.password=your_password
   spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
   ```

## Configuration

### Application Properties

Key configuration in `src/main/resources/application.properties`:

```properties
# Server Port
server.port=8080

# Database (H2)
spring.datasource.url=jdbc:h2:mem:tuitiondb
spring.datasource.username=sa
spring.datasource.password=

# JPA Settings
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# H2 Console
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console

# CORS (for Angular frontend)
spring.web.cors.allowed-origins=http://localhost:4200
spring.web.cors.allowed-methods=GET,POST,PUT,DELETE,OPTIONS
spring.web.cors.allowed-headers=*
```

### Changing Server Port

Update `application.properties`:

```properties
server.port=8081
```

## Testing

### Running Tests

```bash
mvn test
```

### Manual API Testing

You can use:

- **Postman**: Import collection and test endpoints
- **cURL**: Command-line tool
- **Browser**: For GET requests
- **Frontend Application**: Integrated Angular frontend

### Example cURL Commands

**Register a Student**:

```bash
curl -X POST http://localhost:8080/api/students \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "John Doe",
    "classGrade": "Grade 5",
    "contactNumber": "+1234567890"
  }'
```

**Record a Payment**:

```bash
curl -X POST http://localhost:8080/api/fees \
  -H "Content-Type: application/json" \
  -d '{
    "studentId": 1,
    "amountPaid": 500.00,
    "paymentDate": "2024-01-15",
    "paymentMonth": "2024-01",
    "paymentYear": 2024,
    "paymentMethod": "CASH"
  }'
```

## Troubleshooting

### Port Already in Use

If port 8080 is already in use:

**Windows**:

```bash
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

**Linux/Mac**:

```bash
lsof -ti:8080 | xargs kill -9
```

Or change the port in `application.properties`.

### Maven Build Fails

1. Clear Maven cache:

   ```bash
   mvn clean
   ```

2. Delete `target` folder and rebuild:

   ```bash
   rm -rf target
   mvn clean install
   ```

### Database Connection Issues

- Verify H2 console is accessible
- Check `application.properties` for correct database URL
- Ensure database tables are created (JPA should auto-create)

### CORS Issues

If you're accessing from a different frontend URL:

1. Update `application.properties`:

   ```properties
   spring.web.cors.allowed-origins=http://localhost:4200,http://localhost:3000
   ```

2. Or configure CORS in a configuration class for more flexibility

### Java Version Issues

Ensure you're using Java 17 or higher:

```bash
java -version
javac -version
```

Update `JAVA_HOME` environment variable if needed.

## Development Tips

1. **Auto-reload**: Spring Boot DevTools enables automatic restart on code changes
2. **SQL Logging**: Set `spring.jpa.show-sql=true` to see generated SQL queries
3. **Exception Handling**: Global exception handler catches and formats errors
4. **Validation**: Use `@Valid` annotation in controllers for input validation

## Production Deployment

For production deployment:

1. Use a persistent database (PostgreSQL/MySQL)
2. Disable H2 console
3. Set proper CORS origins
4. Enable security (Spring Security)
5. Use environment variables for sensitive configuration
6. Set `spring.jpa.hibernate.ddl-auto=validate` or `none`

## License

This project is created for educational/demonstration purposes.
