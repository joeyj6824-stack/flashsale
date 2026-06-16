# High-Level Design: FlashSale Service

## 1. Architectural Overview

The FlashSale service will adopt a microservices-oriented architecture, leveraging Spring Boot for individual service development. This approach facilitates independent deployment, scaling, and maintenance of components, aligning with the non-functional requirements for scalability and extensibility. The system will consist of several core services:

*   **Authentication Service:** Handles user registration, login, logout, and OTP verification.
*   **Flash Sale Service:** Manages flash sale configurations, product listings, and purchase operations.
*   **Inventory Service:** Manages product inventory and ensures consistency across the system.
*   **API Gateway (Optional but Recommended):** Acts as a single entry point for all client requests, handling routing, load balancing, authentication, and rate limiting. For this assignment, direct service exposure might be acceptable, but a gateway is crucial for production.

## 2. Component Diagram

![Component Diagram](https://private-us-east-1.manuscdn.com/sessionFile/C8e5GTM1mc9aG3FrZu43Ei/sandbox/JSIB2Zatp3EYcIO7Z4iVob-images_1781621702504_na1fn_L2hvbWUvdWJ1bnR1L2NvbXBvbmVudF9kaWFncmFt.png?Policy=eyJTdGF0ZW1lbnQiOlt7IlJlc291cmNlIjoiaHR0cHM6Ly9wcml2YXRlLXVzLWVhc3QtMS5tYW51c2Nkbi5jb20vc2Vzc2lvbkZpbGUvQzhlNUdUTTFtYzlhRzNGclp1NDNFaS9zYW5kYm94L0pTSUIyWmF0cDNFWWNJTzdaNGlWb2ItaW1hZ2VzXzE3ODE2MjE3MDI1MDRfbmExZm5fTDJodmJXVXZkV0oxYm5SMUwyTnZiWEJ2Ym1WdWRGOWthV0ZuY21GdC5wbmciLCJDb25kaXRpb24iOnsiRGF0ZUxlc3NUaGFuIjp7IkFXUzpFcG9jaFRpbWUiOjE3OTg3NjE2MDB9fX1dfQ__&Key-Pair-Id=K2HSFNDJXOU9YS&Signature=dSGXyb1pv8sJbwec1DOpMG0fDEWt2011sdtOwy7A4wq9zLBlaALEPeWUgqWEtL5MJiV~Hr5qp9qCHWuypWHZoOdsXPkSGw3AP8E6Q675gw4Anspb0wPvT4QjKPqM60D6mMcoHrZYeUyKi7qnYOqi~VSNxCTWk2vlC908dHs04kpf~aY54o1aw5hSFzWhUbup8-AyeBZ4e-ireZuIrn6m~dxo4~RHHuH4ZvZQkYucxPdF~ah5zekCONHQMhWHDXlRv-CuCsMYiw1z9SywkUXyzQYFTFCtv7LURRq85tcjRCtWukqQMGQpe8A5D0CGyDKGtzG3TS0ntY4ke1wPSUZqkw__)

## 3. Key Architectural Decisions

*   **Stateless Services:** All services will be designed to be stateless to support horizontal scaling and deployment in multi-instance environments. Session management will be handled externally (e.g., JWT tokens).
*   **Database per Service (Logical Separation):** While a single physical database might be used for simplicity in this assignment, each service will have its logically separate schema or tables to maintain data independence and facilitate future migration to separate databases.
*   **Asynchronous Communication:** A message queue will be used for asynchronous communication between services, particularly for inventory updates, to ensure eventual consistency, prevent duplicate processing, and improve system responsiveness. This addresses the requirement for inventory synchronization without processing duplicates.
*   **Concurrency Control:** Mechanisms like optimistic locking, distributed locks, or transactional outbox patterns will be employed within the Flash Sale Service to ensure correctness during concurrent purchase requests and prevent overselling.
*   **Security:** JWT (JSON Web Tokens) will be used for authentication and authorization. API Gateway (if implemented) will handle initial authentication and pass user context to downstream services. Critical APIs will have appropriate access controls.
*   **Containerization:** Docker and Docker Compose will be used for local development and deployment, ensuring a consistent environment and ease of setup.

## 4. Data Flow Example: Flash Sale Purchase

1.  **User Request:** A user sends a purchase request to the API Gateway.
2.  **Authentication/Authorization:** API Gateway (or Flash Sale Service) validates the user's JWT token.
3.  **Flash Sale Service:**
    *   Checks if the flash sale is active and if the product is available.
    *   Checks if the user has already purchased a flash sale item today.
    *   Attempts to decrement the product quantity and record the order in a transactional manner, ensuring atomicity and handling concurrency (e.g., using a distributed lock or optimistic locking).
    *   If successful, publishes an 
order event to the message queue.
4.  **Message Queue:** The order event is picked up by the Inventory Service.
5.  **Inventory Service:** Updates the global product inventory based on the purchase event, ensuring no duplicate processing.

## 5. API Design

### 5.1. Authentication Service APIs

| Endpoint                 | Method | Description                                                                 | Request Body                                        | Response Body                                       |
| :----------------------- | :----- | :-------------------------------------------------------------------------- | :-------------------------------------------------- | :-------------------------------------------------- |
| `/auth/register`         | POST   | Registers a new user with email/phone and sends OTP.                        | `{ "identifier": "email/phone", "password": "..." }` | `{ "message": "OTP sent" }`                       |
| `/auth/verify-otp`       | POST   | Verifies OTP for registration.                                              | `{ "identifier": "email/phone", "otp": "..." }` | `{ "token": "JWT_TOKEN" }`                        |
| `/auth/login`            | POST   | Logs in a user and returns a JWT token.                                     | `{ "identifier": "email/phone", "password": "..." }` | `{ "token": "JWT_TOKEN" }`                        |
| `/auth/logout`           | POST   | Invalidates the user's session/token.                                       | `(None)`                                            | `{ "message": "Logged out" }`                     |

### 5.2. Flash Sale Service APIs

| Endpoint                 | Method | Description                                                                 | Request Body                                        | Response Body                                       |
| :----------------------- | :----- | :-------------------------------------------------------------------------- | :-------------------------------------------------- | :-------------------------------------------------- |
| `/flashsale/current`     | GET    | Retrieves products currently in flash sale.                                 | `(None)`                                            | `[ { "productId": "...", "name": "...", "price": "...", "quantityAvailable": "..." } ]` |
| `/flashsale/purchase`    | POST   | Allows a user to purchase a flash sale product.                             | `{ "productId": "...", "quantity": 1 }`         | `{ "orderId": "...", "status": "success" }`   |

### 5.3. Inventory Service APIs (Internal/Event-Driven)

These APIs are primarily for internal service communication or triggered by message queue events.

| Endpoint                 | Method | Description                                                                 | Request Body                                        | Response Body                                       |
| :----------------------- | :----- | :-------------------------------------------------------------------------- | :-------------------------------------------------- | :-------------------------------------------------- |
| `/inventory/update`      | POST   | Updates inventory for a product (e.g., after a purchase).                   | `{ "productId": "...", "change": -1 }`          | `{ "message": "Inventory updated" }`              |

## 6. Database Design

### 6.1. User Management (Authentication Service)

**Table: `users`**

| Column Name | Data Type    | Constraints                  | Description                                     |
| :---------- | :----------- | :--------------------------- | :---------------------------------------------- |
| `id`        | UUID/BIGINT  | PRIMARY KEY, AUTO_INCREMENT  | Unique user identifier                          |
| `email`     | VARCHAR(255) | UNIQUE, NULLABLE             | User's email address                            |
| `phone`     | VARCHAR(20)  | UNIQUE, NULLABLE             | User's phone number                             |
| `password_hash` | VARCHAR(255) | NOT NULL                     | Hashed password                                 |
| `otp_secret` | VARCHAR(255) | NULLABLE                     | Secret for OTP generation/verification          |
| `otp_expires_at` | DATETIME     | NULLABLE                     | Timestamp when OTP expires                      |
| `created_at` | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP | Record creation timestamp                       |
| `updated_at` | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Last update timestamp                           |

**Table: `user_balances` (Assumption: pre-existing balance)**

| Column Name | Data Type    | Constraints                  | Description                                     |
| :---------- | :----------- | :--------------------------- | :---------------------------------------------- |
| `user_id`   | UUID/BIGINT  | PRIMARY KEY, FOREIGN KEY (users.id) | User identifier                                 |
| `balance`   | DECIMAL(10,2)| NOT NULL, DEFAULT 0.00       | User's current balance                          |
| `currency`  | VARCHAR(10)  | NOT NULL, DEFAULT 'VND'      | Currency of the balance                         |
| `updated_at` | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Last update timestamp                           |

### 6.2. Flash Sale Management (Flash Sale Service)

**Table: `flash_sales`**

| Column Name      | Data Type    | Constraints                  | Description                                     |
| :--------------- | :----------- | :--------------------------- | :---------------------------------------------- |
| `id`             | UUID/BIGINT  | PRIMARY KEY, AUTO_INCREMENT  | Unique flash sale identifier                    |
| `name`           | VARCHAR(255) | NOT NULL                     | Name of the flash sale                          |
| `start_time`     | DATETIME     | NOT NULL                     | Start time of the flash sale slot               |
| `end_time`       | DATETIME     | NOT NULL                     | End time of the flash sale slot                 |
| `created_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP | Record creation timestamp                       |
| `updated_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Last update timestamp                           |

**Table: `flash_sale_products`**

| Column Name      | Data Type    | Constraints                  | Description                                     |
| :--------------- | :----------- | :--------------------------- | :---------------------------------------------- |
| `id`             | UUID/BIGINT  | PRIMARY KEY, AUTO_INCREMENT  | Unique flash sale product identifier            |
| `flash_sale_id`  | UUID/BIGINT  | NOT NULL, FOREIGN KEY (flash_sales.id) | Reference to the flash sale                     |
| `product_id`     | UUID/BIGINT  | NOT NULL, UNIQUE (flash_sale_id, product_id) | Reference to the actual product (from `products` table) |
| `sale_price`     | DECIMAL(10,2)| NOT NULL                     | Price of the product during flash sale          |
| `original_quantity` | INT          | NOT NULL                     | Initial quantity configured for the flash sale  |
| `available_quantity` | INT          | NOT NULL                     | Current available quantity (decremented on purchase) |
| `created_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP | Record creation timestamp                       |
| `updated_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Last update timestamp                           |

**Table: `flash_sale_orders`**

| Column Name      | Data Type    | Constraints                  | Description                                     |
| :--------------- | :----------- | :--------------------------- | :---------------------------------------------- |
| `id`             | UUID/BIGINT  | PRIMARY KEY, AUTO_INCREMENT  | Unique order identifier                         |
| `user_id`        | UUID/BIGINT  | NOT NULL, FOREIGN KEY (users.id) | User who made the purchase                      |
| `flash_sale_product_id` | UUID/BIGINT  | NOT NULL, FOREIGN KEY (flash_sale_products.id) | Reference to the flash sale product             |
| `quantity`       | INT          | NOT NULL, DEFAULT 1          | Quantity purchased (always 1 for this assignment) |
| `total_amount`   | DECIMAL(10,2)| NOT NULL                     | Total amount paid for the order                 |
| `order_date`     | DATE         | NOT NULL                     | Date of the order (for daily purchase limit)    |
| `status`         | VARCHAR(50)  | NOT NULL                     | Order status (e.g., 'PENDING', 'COMPLETED', 'FAILED') |
| `created_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP | Record creation timestamp                       |
| `updated_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Last update timestamp                           |

### 6.3. Product Inventory (Inventory Service)

**Table: `products`**

| Column Name      | Data Type    | Constraints                  | Description                                     |
| :--------------- | :----------- | :--------------------------- | :---------------------------------------------- |
| `id`             | UUID/BIGINT  | PRIMARY KEY, AUTO_INCREMENT  | Unique product identifier                       |
| `name`           | VARCHAR(255) | NOT NULL                     | Product name                                    |
| `description`    | TEXT         | NULLABLE                     | Product description                             |
| `sku`            | VARCHAR(100) | UNIQUE, NOT NULL             | Stock Keeping Unit                              |
| `global_quantity` | INT          | NOT NULL                     | Total quantity of the product in global inventory |
| `created_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP | Record creation timestamp                       |
| `updated_at`     | DATETIME     | NOT NULL, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | Last update timestamp                           |

**Note on Concurrency:** For `flash_sale_products.available_quantity` and `products.global_quantity`, optimistic locking (e.g., using a version column) or explicit row-level locking during transactions will be crucial to ensure data integrity under high concurrency. For the 
Flash Sale Service, a combination of database transactions and potentially a distributed lock (e.g., Redlock with Redis) could be used to manage the `available_quantity` to prevent overselling and ensure the 'one purchase per user per day' rule is enforced correctly.
