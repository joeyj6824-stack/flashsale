
# FR
Build a system for register, login, and logout using email and phone number.

Each function uses only one API endpoint, distinguishing email/phone based on the input.

Includes OTP verification to validate that the email or phone number is valid (OTP sending is mocked via log/DB/outbox).

Ensure the following:

User authentication
Information security
No exposure of sensitive data

# Non FC
3.1 Security

The service must ensure basic security principles for the backend system.

Important APIs must be properly protected.

3.2 Performance

The system is expected to handle at least 500 TPS under reasonable conditions.

3.3 Scalability

The code must be designed to:

Work properly in a multi-instance environment
Avoid relying on instance-local state
Not require actual multi-instance deployment, but the design must support it
3.4 Extensibility

The codebase should be clean, readable, and easy to extend:

Ability to add new products
Ability to extend flash sale conditions
Ability to add new APIs in the future