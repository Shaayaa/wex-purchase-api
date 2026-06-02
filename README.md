# Purchase Transactions Service

This is a Spring Boot application that provides a RESTful API for managing purchase transactions.

## Getting Started

### Prerequisites

*   Java 21 Development Kit (JDK)
*   Apache Maven 3.6+

### Building the Application

To build the project, navigate to the root directory of the application and run:

```bash
./mvnw clean install
```

### Running the Application (Development Profile)

To run the application with the H2 in-memory database and H2 console enabled, activate the `dev` Spring profile.

```bash
java -jar target/purchase-transactions-1.0.0.jar --spring.profiles.active=dev
```

The application will start on `http://localhost:8080`.

### Accessing the H2 Console

Once the application is running with the `dev` profile, you can access the H2 console at:

`http://localhost:8080/h2-console`

Use the following settings to connect:

*   **Driver Class**: `org.h2.Driver`
*   **JDBC URL**: `jdbc:h2:mem:transactions_db;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL`
*   **User Name**: `sa`
*   **Password**: (Leave empty)

### API Documentation (Swagger UI)

The interactive API documentation is available at:

`http://localhost:8080/swagger-ui.html`

## Running Tests

To run all unit and integration tests, execute:

```bash
./mvnw test
```
