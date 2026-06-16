# Functional and Non-Functional Requirements

## 1. Functional Requirements

### 1.1. Authentication Service

*   **User Registration:** Allow users to register using either an email address or a phone number. A single API endpoint should handle both methods, distinguishing between them based on the input format.
*   **User Login:** Enable users to log in using their registered email or phone number. A single API endpoint should handle both methods.
*   **User Logout:** Provide an API endpoint for users to securely log out.
*   **OTP Verification:** Implement an OTP (One-Time Password) verification mechanism to validate email addresses or phone numbers during registration. The OTP sending mechanism can be mocked (e.g., logging to console, storing in DB, or using an outbox pattern).
*   **User Authentication:** The system must authenticate users to ensure only legitimate users can access protected resources.
*   **Information Security:** Ensure user information, especially sensitive data, is securely handled and stored.
*   **Sensitive Information Protection:** Prevent the exposure of sensitive user information through APIs or system responses.

### 1.2. Flash Sale Service

*   **Flash Sale Configuration:** Allow the configuration of multiple flash sale time slots per day. Each time slot must include:
    *   A list of products.
    *   A limited quantity for each product.
    *   A specific selling price (amount) for each product.
*   **Database-Managed Configuration:** All flash sale configurations must be stored and managed in a database, not hard-coded.
*   **Current Flash Sale Products API:** Provide an API to retrieve the list of products currently available in an active flash sale time slot.
*   **Product Purchase API:** Allow users to purchase flash sale products only within their valid time slots.
*   **Balance Assumption:** Assume users have a pre-existing balance in the system for purchases.
*   **Quantity Constraint:** The system must strictly prevent selling more products than the configured limited quantity for a flash sale.
*   **One Purchase Per User Per Day:** Each user is allowed to purchase only one flash sale product per day.
*   **Concurrency Control:** Ensure data consistency and correctness when multiple concurrent requests attempt to purchase the same flash sale product.

### 1.3. Inventory Synchronization

*   **Inventory Update:** Implement a mechanism to synchronize product inventory. Inventory must be updated appropriately when product-related changes occur or when a purchase is made.
*   **Idempotency:** The synchronization mechanism must prevent duplicate processing of inventory updates.
*   **Data Consistency:** Ensure inventory data remains consistent across the system.

## 2. Non-Functional Requirements

### 2.1. Security

*   **Basic Backend Security Principles:** The service must adhere to fundamental backend security principles.
*   **API Protection:** Critical APIs must be adequately protected (e.g., authentication, authorization, rate limiting).

### 2.2. Performance

*   **Throughput:** The system is expected to handle at least 500 Transactions Per Second (TPS) under reasonable conditions.

### 2.3. Scalability

*   **Multi-Instance Compatibility:** The code must be designed to run effectively in a multi-instance environment.
*   **Statelessness:** The application should be stateless, meaning it should not rely on local instance-specific state.
*   **Design for Scalability:** The architecture and design must support horizontal scaling, even if actual multi-instance deployment is not required for the assignment.

### 2.4. Extensibility

*   **Clear and Readable Codebase:** The codebase should be clear, readable, and easy to understand.
*   **Product Expansion:** The system should allow for easy addition of new products.
*   **Flash Sale Condition Expansion:** The system should be extensible to allow for the addition of new flash sale conditions or rules.
*   **API Expansion:** The system should be designed to easily accommodate new API endpoints in the future.

## 3. Development Environment

*   **Docker/Docker Compose:** Provide Docker/Docker Compose configurations to enable easy setup and execution of the system without additional dependency installations.
*   **README Documentation:** Include a clear `README` file with instructions on how to build and run the project locally, details about key APIs, and any design assumptions made.

## 4. Submission Guidelines

*   **GitHub Repository:** The source code must be pushed to a public GitHub repository.
*   **Presentation (if applicable):** Be prepared to present the solution, covering overall architecture, concurrency handling, ensuring flash sale quantity correctness, and future extensibility.
