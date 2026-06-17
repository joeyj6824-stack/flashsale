# Xây dựng hệ thống register, login, logout cho email và phone number.
# Mỗi chức năng chỉ dùng 1 API duy nhất, phân biệt email/phone thông qua input.
# Có OTP verification để xác thực email hoặc phone là hợp lệ (mock send bằng log/DB/outbox).
# Đảm bảo các yếu tố:
# Xác thực người dùng
# Bảo mật thông tin
# Không lộ thông tin nhạy cảm


Limit middleware
Logger middleware
Authn middleware
Authz middleware

Limit request api
Short expire otp
JWT access token, refresh token
JWT body no-sensitive data 
