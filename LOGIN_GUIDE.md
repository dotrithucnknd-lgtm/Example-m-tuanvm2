# 🔐 Hệ Thống Quản Lý Kho - Hướng Dẫn Đăng Nhập

## 📋 Cập Nhật: Database Schema SQL Server

Hệ thống đã được cập nhật để hoạt động với **SQL Server** thay vì H2 Database, phù hợp với schema đã cung cấp.

## 🔧 Cấu Hình Database

### Bước 1: Cài đặt SQL Server
- Đảm bảo SQL Server đang chạy trên máy của bạn
- Mặc định: `localhost:1433`

### Bước 2: Cập nhật thông tin kết nối
Sửa file `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=cereal_management;encrypt=true;trustServerCertificate=true
spring.datasource.username=sa
spring.datasource.password=your_password_here
```

### Bước 3: Tạo database
Chạy lệnh SQL sau trên SQL Server:

```sql
CREATE DATABASE cereal_management;
```

## 📊 Cấu Trúc Database

Hệ thống sử dụng các bảng chính:

### 1. **Xác Thực & Phân Quyền**
- `[USER]` - Bảng người dùng
- `ROLE` - Bảng vai trò (ADMIN, MANAGER, STAFF, VIEWER)
- `PERMISSION` - Bảng quyền hạn
- `USER_ROLE` - Liên kết User-Role
- `ROLE_PERMISSION` - Liên kết Role-Permission

### 2. **Dữ Liệu Chính**
- `PRODUCT` - Sản phẩm
- `PRODUCT_RULE` - Luật quy định sản phẩm
- `WAREHOUSE` - Kho hàng
- `STORAGE_ZONE` - Khu lưu trữ
- `STORAGE_LOCATION` - Vị trí lưu trữ

### 3. **Tồn Kho**
- `INVENTORY_BATCH` - Lô hàng
- `INVENTORY_TRANSACTION` - Giao dịch tồn kho
- `INVENTORY_SNAPSHOT` - Ảnh chụp tồn kho

### 4. **Kiểm Chất Lượng**
- `QUALITY_CHECK` - Kiểm tra chất lượng
- `SYSTEM_ALERT` - Cảnh báo hệ thống

## 🚀 Chạy Ứng Dụng

```bash
mvn clean install
mvn spring-boot:run
```

Truy cập: `http://localhost:8080/auth/login`

## 📝 Tạo Tài Khoản Người Dùng

### Phương pháp 1: Sử dụng SQL Server Management Studio

```sql
-- Bước 1: Tạo người dùng
INSERT INTO [USER] (username, password, email, full_name, status)
VALUES ('admin', 'bcrypt_encoded_password_here', 'admin@example.com', 'Admin User', 'ACTIVE');

-- Bước 2: Tạo role (nếu chưa có)
INSERT INTO ROLE (role_code, role_name, description)
VALUES ('ADMIN', 'Administrator', 'Full system access');

-- Bước 3: Gán role cho user
INSERT INTO USER_ROLE (user_id, role_id)
VALUES (1, 1); -- user_id = 1, role_id = 1
```

### Phương pháp 2: Sử dụng Java Application
Tạo một startup runner hoặc API endpoint để tạo tài khoản admin khi khởi động ứng dụng lần đầu.

## 🔐 Mã Hóa Mật Khẩu

Mật khẩu được mã hóa sử dụng **BCrypt**. Để tạo mật khẩu BCrypt:

```java
// Trong Spring Boot
PasswordEncoder encoder = new BCryptPasswordEncoder();
String encodedPassword = encoder.encode("password123");
```

Hoặc dùng công cụ online: https://bcrypt-generator.com/

**Ví dụ mật khẩu được mã hóa cho "password123":**
```
$2a$10$slYQmyNdGzin7olVN3p5Be7DlH.PKZbv5H8KnzzVgXXbVxzy7KLKA
```

## 👥 Quản Lý Người Dùng

### Tạo Người Dùng Mới

```sql
-- 1. Tạo user
INSERT INTO [USER] (username, password, email, full_name, status, created_at)
VALUES ('john.doe', '$2a$10$slYQmyNdGzin7olVN3p5Be7DlH.PKZbv5H8KnzzVgXXbVxzy7KLKA', 
        'john@example.com', 'John Doe', 'ACTIVE', GETDATE());

-- 2. Gán role
INSERT INTO USER_ROLE (user_id, role_id)
SELECT u.user_id, r.role_id 
FROM [USER] u, ROLE r 
WHERE u.username = 'john.doe' AND r.role_code = 'STAFF';
```

### Khóa/Mở Khóa Tài Khoản

```sql
-- Khóa tài khoản
UPDATE [USER] SET status = 'INACTIVE' WHERE username = 'john.doe';

-- Mở khóa tài khoản
UPDATE [USER] SET status = 'ACTIVE' WHERE username = 'john.doe';
```

## 📱 Các URL Chính

| URL | Mô Tả |
|-----|-------|
| `/auth/login` | Trang đăng nhập |
| `/auth/logout` | Đăng xuất |
| `/dashboard` | Dashboard (yêu cầu đăng nhập) |
| `/` | Trang chủ |
| `/home` | Trang chủ (alternative) |

## 🎯 Chức Năng Hiện Tại

✅ **Đặc điểm:**
- Đăng nhập với username/password
- Xác thực mật khẩu sử dụng BCrypt
- Kiểm tra trạng thái tài khoản (ACTIVE/INACTIVE)
- Lấy thông tin role của người dùng
- Lưu phiên làm việc
- Đăng xuất an toàn

❌ **Không có:**
- Đăng ký online (Admin tạo tài khoản)
- Quên mật khẩu
- 2FA

## 🔒 Bảo Mật

- Mật khẩu mã hóa BCrypt
- Session-based authentication
- CSRF protection (sẽ thêm sau)
- Input validation

## 📚 Cấu Trúc Project

```
src/main/java/com/cereal_management/
├── controller/
│   ├── AuthController.java        # Xử lý đăng nhập/đăng xuất
│   ├── DashboardController.java   # Dashboard
│   └── HomeController.java        # Trang chủ
├── model/
│   ├── User.java                  # Entity User
│   ├── Role.java                  # Entity Role
│   ├── Permission.java            # Entity Permission
│   ├── UserRole.java              # Entity liên kết
│   └── RolePermission.java        # Entity liên kết
├── repository/
│   └── UserRepository.java        # Truy cập database
├── service/
│   └── UserService.java           # Business logic
└── config/
    └── SecurityConfig.java        # Cấu hình bảo mật

src/main/resources/
├── templates/
│   ├── auth/
│   │   ├── login.html             # Trang đăng nhập
│   │   └── register.html          # (Đã xóa)
│   ├── dashboard.html             # Trang dashboard
│   └── home.html                  # Trang chủ
└── application.properties         # Cấu hình ứng dụng
```

## ⚙️ Tiếp Theo

1. **Tạo Admin Account** - Sử dụng SQL để tạo tài khoản admin đầu tiên
2. **Cấu Hình Role & Permission** - Thêm các role khác nhau
3. **Thêm Authorization** - Bảo vệ các endpoint bằng role-based access
4. **Tạo API Quản Lý User** - Endpoint để admin quản lý user (chỉ dành cho admin)
5. **Audit Log** - Ghi lại tất cả hành động người dùng

## 💡 Ghi Chú

- Database sẽ tự động tạo tables khi ứng dụng khởi động (`ddl-auto=update`)
- Cần tạo **ít nhất 1 ROLE** trước khi tạo user đầu tiên
- Tất cả user mới phải được gán **ít nhất 1 ROLE**

---

**Phiên Bản:** 1.0.0  
**Cập Nhật:** Tháng 1, 2026  
**Database:** SQL Server 2012+
