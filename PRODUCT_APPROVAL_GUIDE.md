# 📋 Hướng Dẫn: Hệ Thống Thêm & Duyệt Sản Phẩm

## 📌 Tổng Quan

Hệ thống đã được nâng cấp để hỗ trợ **2 kiểu thêm sản phẩm** với quy trình duyệt khác nhau:

### 1️⃣ **Manager (Quản Lý Kho)**
- ✅ Thêm sản phẩm → **Auto duyệt (APPROVED)**
- ❌ **Không bắt buộc** upload ảnh
- 🎯 Tên vai trò: `ROLE_WAREHOUSE_MANAGER`

### 2️⃣ **Staff (Nhân Viên)**
- ✅ Thêm sản phẩm → **Chờ duyệt (PENDING)**
- 🖼️ **Bắt buộc** upload ảnh
- 📋 Cần Manager duyệt trước khi xuất hiện
- 🎯 Tên vai trò: `ROLE_WAREHOUSE_STAFF`

---

## 🚀 Quy Trình Sử Dụng

### **Bước 1: Thêm Sản Phẩm**

#### Cho Manager:
1. Vào trang **Danh Sách Sản Phẩm** (`/publicProduct`)
2. Click **"Thêm Sản Phẩm Mới"** (nút xanh)
3. Điền thông tin:
   - Mã Sản Phẩm (VD: RICE-01)
   - Tên Sản Phẩm
   - Phân Loại
   - Đơn Vị Tính
   - Xuất Xứ
   - Ảnh (tùy chọn)
4. Click **"Thêm Sản Phẩm"**
5. ✅ Sản phẩm ngay lập tức xuất hiện trong danh sách

#### Cho Staff:
1. Vào trang **Danh Sách Sản Phẩm** (`/publicProduct`)
2. Click **"Thêm Sản Phẩm Mới"** (nút xanh)
3. Điền **tất cả thông tin** giống Manager
4. **⚠️ BẮT BUỘC:** Upload ảnh sản phẩm (JPG, PNG, GIF...)
5. Click **"Thêm Sản Phẩm"**
6. ⏳ Sản phẩm vào hàng chờ duyệt, **không xuất hiện** trong danh sách công khai

---

### **Bước 2: Duyệt Sản Phẩm** (Chỉ Manager)

1. Vào trang **Danh Sách Sản Phẩm** (`/publicProduct`)
2. Click **"Duyệt Sản Phẩm"** (nút xanh dương)
   - Nếu có sản phẩm chờ duyệt, sẽ hiển thị **số lượng** (badge đỏ)

#### 3 Tab Duyệt:

**🕐 Tab "Chờ Duyệt":**
- Hiển thị tất cả sản phẩm Staff đã thêm
- Nhấn **"Duyệt"** để phê duyệt
- Nhấn **"Từ chối"** để loại bỏ

**✅ Tab "Đã Duyệt":**
- Hiển thị sản phẩm đã duyệt
- Hiển thị thông tin từ các lần duyệt

**❌ Tab "Từ Chối":**
- Hiển thị sản phẩm bị từ chối
- Staff có thể thêm lại sau khi sửa chữa

---

## 🗄️ Cấu Trúc Dữ Liệu

### Các Trường Mới trong Product:
```sql
[image_path] NVARCHAR(500)           -- Đường dẫn ảnh sản phẩm
[approval_status] VARCHAR(20)        -- APPROVED | PENDING | REJECTED
[created_by] BIGINT                  -- ID người tạo sản phẩm
[created_date] DATETIME2             -- Ngày tạo
```

### Trạng Thái Duyệt:
- `APPROVED` - Đã duyệt, xuất hiện trong danh sách công khai
- `PENDING` - Chờ duyệt, ẩn khỏi danh sách công khai
- `REJECTED` - Bị từ chối, có thể được Staff thêm lại

---

## 🔧 Cài Đặt Database

### Chạy Migration Script:
```sql
-- File: src/main/resources/db/migration_product_approval.sql
ALTER TABLE [product] 
ADD 
    [image_path] NVARCHAR(500),
    [approval_status] VARCHAR(20) DEFAULT 'APPROVED',
    [created_by] BIGINT,
    [created_date] DATETIME2 DEFAULT GETDATE();

CREATE INDEX idx_product_approval_status ON [product]([approval_status]);
```

**Thực hiện:**
1. Mở SQL Server Management Studio
2. Kết nối để cơ sở dữ liệu
3. Copy & Paste script từ `migration_product_approval.sql`
4. Chạy

---

## 📂 Tệp Thay Đổi & Tạo Mới

### ✏️ **Cập Nhật:**
1. `Product.java` - Entity
   - Thêm: `imagePath`, `approvalStatus`, `createdBy`, `createdDate`

2. `ProductRepository.java` - Repository
   - Thêm: `findByApprovalStatus(String approvalStatus)`

3. `ProductController.java` - Controller
   - **Thêm:**
     - `GET /products/add-form` - Form thêm sản phẩm
     - `POST /products/add` - Xử lý thêm sản phẩm
     - `GET /products/approval` - Trang duyệt sản phẩm
     - `POST /products/{id}/approve` - Duyệt sản phẩm
     - `POST /products/{id}/reject` - Từ chối sản phẩm
     - `GET /publicProduct` - Hiển thị chỉ sản phẩm APPROVED

4. `publicProduct.html` - Template
   - Thêm: Nút "Thêm Sản Phẩm" & "Duyệt Sản Phẩm"
   - Cập nhật: Chỉ hiển thị sản phẩm có `approval_status = 'APPROVED'`

### 🆕 **Tạo Mới:**
1. `product-form.html` - Form thêm sản phẩm
   - Hỗ trợ upload ảnh
   - Xác thực bắt buộc ảnh cho Staff
   - Preview ảnh trước khi thêm

2. `product-approval.html` - Trang duyệt sản phẩm
   - 3 Tab: Chờ duyệt | Đã duyệt | Từ chối
   - Hiển thị thông tin sản phẩm & người tạo
   - Nút duyệt/từ chối

3. `migration_product_approval.sql` - Script database
   - Thêm cột mới & index

---

## 🔒 Bảo Mật

- ✅ **Manager:** `@PreAuthorize("hasRole('WAREHOUSE_MANAGER')")`
- ✅ **Staff:** `@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")`
- ✅ Chỉ Manager có thể duyệt sản phẩm
- ✅ Chỉ sản phẩm APPROVED mới xuất hiện công khai

---

## 📸 Upload Ảnh

### Cấu Hình:
- **Thư mục lưu:** `public/images/products/`
- **Định dạng hỗ trợ:** JPG, PNG, GIF, WebP
- **Đặt tên file:** `{productCode}_{uuid}.{ext}`
- **Đường dẫn lưu DB:** `/images/products/{fileName}`

### Ví Dụ:
```
Sản phẩm: RICE-01
Upload: rice-01.jpg
Lưu thành: RICE-01_a1b2c3d4-e5f6.jpg
Đường dẫn DB: /images/products/RICE-01_a1b2c3d4-e5f6.jpg
```

---

## ❓ FAQ

**Q: Staff có thể thêm sản phẩm mà không upload ảnh không?**
A: Không, Manager sẽ thấy lỗi và phải upload ảnh mới.

**Q: Manager có thể từ chối sản phẩm sau khi duyệt?**
A: Không, hiện tại chỉ có thể duyệt hoặc từ chối từ trạng thái PENDING.

**Q: Hình ảnh được lưu ở đâu?**
A: Lưu trong thư mục `public/images/products/` của server.

**Q: Có thể xóa sản phẩm không?**
A: Tính năng xóa chưa được thêm vào, chỉ có duyệt/từ chối.

**Q: Nếu từ chối, Staff thêm lại có reset số lần không?**
A: Không, có thể thêm lại không giới hạn.

---

## 🐛 Troubleshooting

### Lỗi: "Nhân viên phải upload ảnh sản phẩm!"
- **Nguyên nhân:** Staff chưa chọn ảnh
- **Giải pháp:** Nhấn "Chọn ảnh" và chọn file từ máy

### Lỗi: "Product not found"
- **Nguyên nhân:** Sản phẩm không tồn tại trong DB
- **Giải pháp:** Refresh trang hoặc logout/login lại

### Ảnh không hiển thị
- **Nguyên nhân:** Đường dẫn ảnh sai hoặc file không tồn tại
- **Giải pháp:** Kiểm tra folder `public/images/products/`

---

## 📝 Ghi Chú Phát Triển

### Endpoints API:
```
GET   /publicProduct              - Danh sách sản phẩm công khai
GET   /products/add-form          - Form thêm sản phẩm
POST  /products/add               - Xử lý thêm
GET   /products/approval          - Trang duyệt (Manager only)
POST  /products/{id}/approve      - Duyệt sản phẩm
POST  /products/{id}/reject       - Từ chối sản phẩm
```

### Database Queries:
```java
// Lấy sản phẩm APPROVED
List<Product> productRepository.findByApprovalStatus("APPROVED");

// Lấy sản phẩm PENDING
List<Product> productRepository.findByApprovalStatus("PENDING");

// Lấy sản phẩm REJECTED
List<Product> productRepository.findByApprovalStatus("REJECTED");
```

---

## ✅ Checklist Cài Đặt

- [ ] Chạy migration script SQL
- [ ] Build lại project (`mvn clean install`)
- [ ] Restart ứng dụng
- [ ] Kiểm tra bảng `product` có trường mới
- [ ] Đăng nhập với vai trò Manager
- [ ] Test thêm sản phẩm (auto duyệt)
- [ ] Đăng nhập với vai trò Staff
- [ ] Test thêm sản phẩm (chờ duyệt)
- [ ] Manager duyệt sản phẩm Staff
- [ ] Kiểm tra sản phẩm xuất hiện trong danh sách

---

**Ngày cập nhật:** 15/03/2026
**Phiên bản:** 1.0.0
