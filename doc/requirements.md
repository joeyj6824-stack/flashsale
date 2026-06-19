# Backend Take-Home Assignment – Flash Sale Service

## 1. Objective

Build a backend service that provides user authentication and flash sale functionality with the following characteristics:

- Strong security
- High throughput
- Stable operation in a multi-instance environment
- Easy extensibility for future requirements

Candidates are free to design the architecture, data model, and APIs, provided that the requirements below are satisfied.

---

## 2. Scope

### 2.1 Authentication (Register / Login / Logout)

Build a registration, login, and logout system supporting both email and phone numbers.

Requirements:

- Each functionality should expose only one API endpoint, distinguishing email and phone number based on the input.
- OTP verification must be implemented to validate that the email address or phone number is legitimate (sending can be mocked using logs, database records, or an outbox mechanism).

The solution should ensure:

- Proper user authentication
- Protection of sensitive information
- No leakage of confidential data

---

### 2.2 Flash Sale

Implement a flash sale system supporting multiple time slots throughout the day.

Each time slot should contain:

- A list of products
- Limited quantity
- Selling price (amount)

All flash sale configurations must be managed in the database and must not be hard-coded in the source code.

Provide APIs to:

- Retrieve the products currently participating in the flash sale
- Allow users to purchase products only during valid time slots

Assumption:

- Users already have a balance available in the system

Mandatory constraints:

- The system must never sell more than the configured quantity.
- Each user can purchase only one flash sale product per day.
- Correctness must be guaranteed under concurrent requests.

---

### 2.3 Inventory Synchronization

Implement inventory synchronization functionality.

Whenever product information or purchase events change, inventory should be updated accordingly.

The synchronization mechanism must guarantee:

- No duplicate processing
- Data consistency

---

## 3. Non-Functional Requirements

### 3.1 Security

The service should follow fundamental backend security principles.

Critical APIs must be properly protected.

---

### 3.2 Performance

The system is expected to support at least **500 TPS (Transactions Per Second)** under reasonable conditions.

---

### 3.3 Scalability

The codebase should be designed to:

- Operate correctly in a multi-instance environment
- Avoid dependence on local in-memory state
- Support multi-instance deployment, although actual deployment is not required

---

### 3.4 Extensibility

The codebase should be clean, readable, and easy to extend.

It should support:

- Adding new products
- Extending flash sale conditions
- Introducing new APIs in the future

---

## 4. Development Environment

Provide Docker / Docker Compose configuration so that:

- Team members can run the system without installing additional dependencies
- Clear instructions are available in the README for running the project locally

---

## 5. Submission

Source code should be pushed to a public GitHub repository.

The README should describe:

- Build and run instructions
- Main APIs
- Design assumptions

Candidates are encouraged to proactively extend the system with:

- Additional products
- New APIs
- Extra business rules

---

## 6. Presentation

If the coding round is passed, the candidate will present the solution to the interviewer.

The presentation should cover:

- Overall architecture
- Concurrency handling
- How flash sale quantity correctness is guaranteed
- Future scalability and extensibility considerations

---

## 7. Notes

- No UI is required.
- No specific technology stack is mandated, provided that the implementation uses **Java + Spring Boot**.
- Greater emphasis is placed on design thinking, correctness, and extensibility rather than the number of implemented features.