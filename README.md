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

## Manual API Testing Examples

Here are a couple of quick `curl` commands to manually test the API once it's running.

### 1. Create a New Purchase Transaction (POST)

Let's add a new purchase. This will return the transaction's ID.

```bash
curl -X POST http://localhost:8080/api/v1/purchases \
-H "Content-Type: application/json" \
-d '{
  "description": "Office supplies",
  "transactionDate": "2024-03-15",
  "purchaseAmount": 149.99
}'
```

*(You'll get a JSON response with the new transaction's UUID. Copy that ID for the next step!)*

### 2. Retrieve and Convert a Purchase Transaction (GET)

Now, let's fetch that transaction and see its value in Canadian Dollars. Remember to replace `YOUR_TRANSACTION_ID` with the ID you got from the POST request.

```bash
curl -X GET "http://localhost:8080/api/v1/purchases/YOUR_TRANSACTION_ID?currency=Canada-Dollar"
```

*(This will show you the original USD amount, the exchange rate used, and the converted amount in Canadian Dollars.)*
