# Phân Tích Database Schema - Cereal Management System

## 📊 Tổng Quan
Database được thiết kế cho hệ thống **quản lý kho xuất nhập khẩu ngũ cốc** với 9 module chính.

---

## 1️⃣ USER & AUTHORIZATION (5 bảng)
### Mục đích: Quản lý người dùng, vai trò, quyền

| Bảng | Mô tả |
|------|-------|
| **USER** | Thông tin người dùng (username, email, full_name) |
| **ROLE** | Định nghĩa các vai trò (Admin, Warehouse Manager, QC, etc) |
| **PERMISSION** | Danh sách quyền hạn (View, Create, Edit, Delete) |
| **USER_ROLE** | Gán vai trò cho người dùng (N-N) |
| **ROLE_PERMISSION** | Gán quyền cho vai trò (N-N) |

**✅ Điểm mạnh:** Mô hình RBAC rõ ràng, phân quyền linh hoạt

---

## 2️⃣ MASTER DATA (2 bảng)
### Mục đích: Quản lý dữ liệu sản phẩm

| Bảng | Mô tả |
|------|-------|
| **PRODUCT** | Thông tin sản phẩm (code, name, category, origin) |
| **PRODUCT_RULE** | Quy tắc lưu trữ (độ ẩm max, độ nhạy cảm sâu, shelf_life) |

**✅ Điểm mạnh:** Tách biệt quy tắc lưu trữ riêng biệt

---

## 3️⃣ WAREHOUSE & LOCATION (4 bảng)
### Mục đích: Quản lý cơ sở hạ tầng lưu trữ

| Bảng | Mô tả |
|------|-------|
| **CLIMATE_ZONE** | Khu vực khí hậu (HCM, HANOI, CENTRAL) |
| **WAREHOUSE** | Thông tin kho hàng (địa chỉ, condition_type) |
| **STORAGE_ZONE** | Vùng lưu trữ trong kho (Normal/Special Dry, temp/humidity range) |
| **STORAGE_LOCATION** | Vị trí lưu trữ cụ thể |

**✅ Điểm mạnh:** Phân cấp rõ ràng (Zone → Location), hỗ trợ điều kiện khí hậu

---

## 4️⃣ INVENTORY (3 bảng)
### Mục đích: Quản lý hàng tồn kho

| Bảng | Mô tả |
|------|-------|
| **INVENTORY_BATCH** | Batch hàng (batch_code, quantity, import/expiry_date) |
| **INVENTORY_TRANSACTION** | Giao dịch hàng (import/export/move) |
| **INVENTORY_SNAPSHOT** | Snapshot tồn kho theo thời gian (báo cáo) |

**✅ Điểm mạnh:** Theo dõi batch chi tiết, lịch sử giao dịch

**⚠️ Cần cải thiện:**
- Thiếu `current_quantity` trong INVENTORY_BATCH → khó tính toán nhanh
- Nên thêm index trên `batch_id`, `product_id`

---

## 5️⃣ QUALITY CHECK (1 bảng)
### Mục đích: Kiểm chất lượng hàng

| Bảng | Mô tả |
|------|-------|
| **QUALITY_CHECK** | Kết quả kiểm chất lượng (moisture, pest_status, check_result) |

**✅ Điểm mạnh:** Ghi nhận đủ thông tin kiểm chất lượng

**⚠️ Cần cải thiện:**
- Thiếu `quality_grade` hoặc `points` để đánh giá chi tiết
- Nên lưu reference tới PRODUCT_RULE để kiểm tra compliance

---

## 6️⃣ PARTNER & ORDER (3 bảng)
### Mục đích: Quản lý đối tác, đơn hàng

| Bảng | Mô tả |
|------|-------|
| **PARTNER** | Thông tin đối tác (supplier/customer) |
| **IMPORT_EXPORT_ORDER** | Đơn hàng (import/export) |
| **ORDER_ITEM** | Chi tiết đơn hàng |

**✅ Điểm mạnh:** Tách biệt import/export cùng một bảng

**⚠️ Cần cải thiện:**
- Thiếu trường `total_amount` trong IMPORT_EXPORT_ORDER
- Nên thêm `delivery_date`, `approval_status` để theo dõi trạng thái

---

## 7️⃣ KITTING (2 bảng)
### Mục đích: Ghép/tách sản phẩm

| Bảng | Mô tả |
|------|-------|
| **KITTING_ORDER** | Đơn ghép/tách (Create/Break) |
| **KITTING_ORDER_ITEM** | Chi tiết batch trong đơn ghép |

**✅ Điểm mạnh:** Hỗ trợ cả tạo (Create) và tách (Break)

---

## 8️⃣ WEATHER & ALERT (2 bảng)
### Mục đích: Theo dõi thời tiết, cảnh báo

| Bảng | Mô tả |
|------|-------|
| **WEATHER_DATA** | Dữ liệu thời tiết (temp, humidity) |
| **SYSTEM_ALERT** | Cảnh báo hệ thống (WEATHER, INVENTORY, QUALITY, SECURITY) |

**✅ Điểm mạnh:** Hỗ trợ nhiều loại cảnh báo

**⚠️ Cần cải thiện:**
- SYSTEM_ALERT nên thêm `escalation_level` để tự động upgrade độ nghiêm trọng
- Nên thêm bảng ALERT_RULE để quản lý quy tắc cảnh báo

---

## 9️⃣ AUDIT LOG (1 bảng)
### Mục đích: Ghi nhật ký kiểm tra

| Bảng | Mô tả |
|------|-------|
| **audit_log** | Lịch sử thay đổi (user, action, entity, old/new_value) |

**✅ Điểm mạnh:** Chi tiết, có IP address để truy vết

---

## 🎯 TỔNG QUAN TOÀN BỘ

### Số lượng bảng: **23 bảng**
- 5 bảng Authorization
- 2 bảng Master Data
- 4 bảng Warehouse
- 3 bảng Inventory
- 1 bảng Quality
- 3 bảng Partner/Order
- 2 bảng Kitting
- 2 bảng Weather/Alert
- 1 bảng Audit

### Mối quan hệ:
- **Bảng khóa ngoài:** ~25 foreign keys
- **Cấp độ chuẩn hóa:** 3NF (tốt)

---

## ✅ ĐIỂM MẠNH

1. **Cấu trúc logic rõ ràng** - Chia module theo chức năng
2. **RBAC linh hoạt** - Phân quyền chi tiết
3. **Audit trail đầy đủ** - Ghi lại toàn bộ thay đổi
4. **Hỗ trợ batch tracking** - Theo dõi từng lô hàng
5. **Alert system** - Cảnh báo tự động theo quy tắc
6. **Climate zone** - Hỗ trợ lưu trữ theo điều kiện khí hậu

---

## ⚠️ CÓ THỂ CẢI THIỆN

### 1. Performance
- ❌ Thiếu indexes trên các cột thường xuyên query
- ❌ INVENTORY_BATCH cần `current_quantity` view hoặc computed column

### 2. Business Logic
- ❌ QUALITY_CHECK nên link tới PRODUCT_RULE để auto-validate
- ❌ SYSTEM_ALERT cần rule engine

### 3. Data Integrity
- ❌ Thiếu `updated_at` trong nhiều bảng (audit trail)
- ❌ INVENTORY_TRANSACTION nên có CONSTRAINT cho quantity > 0

### 4. Versioning
- ❌ PRODUCT nên lưu version history nếu có change
- ❌ WAREHOUSE, STORAGE_ZONE nên lưu effective_date

---

## 📝 GỢI Ý CẢI THIỆN (Optional)

```sql
-- 1. Thêm PRODUCT_VERSION
CREATE TABLE PRODUCT_VERSION (
    version_id BIGINT IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL,
    version_number INT,
    product_name NVARCHAR(100),
    effective_from DATE,
    effective_to DATE NULL,
    CONSTRAINT FK_VERSION_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

-- 2. Thêm ALERT_RULE
CREATE TABLE ALERT_RULE (
    rule_id BIGINT IDENTITY PRIMARY KEY,
    alert_type VARCHAR(50),
    rule_name NVARCHAR(100),
    condition NVARCHAR(MAX), -- JSON or condition expression
    severity VARCHAR(20),
    enabled BIT DEFAULT 1
);

-- 3. Thêm indexes
CREATE INDEX IDX_INVENTORY_BATCH_PRODUCT ON INVENTORY_BATCH(product_id);
CREATE INDEX IDX_INVENTORY_BATCH_LOCATION ON INVENTORY_BATCH(location_id);
CREATE INDEX IDX_INVENTORY_TRANSACTION_BATCH ON INVENTORY_TRANSACTION(batch_id);
CREATE INDEX IDX_QUALITY_CHECK_BATCH ON QUALITY_CHECK(batch_id);
CREATE INDEX IDX_AUDIT_LOG_USER_DATE ON audit_log(user_id, created_at);
```

---

## 🚀 ĐỂ PHÁT TRIỂN CODE

**Entity Classes cần tạo:**
1. User, Role, Permission, UserRole, RolePermission
2. Product, ProductRule
3. ClimateZone, Warehouse, StorageZone, StorageLocation
4. InventoryBatch, InventoryTransaction, InventorySnapshot
5. QualityCheck
6. Partner, ImportExportOrder, OrderItem
7. KittingOrder, KittingOrderItem
8. WeatherData, SystemAlert
9. AuditLog

**Service/Repository Pattern:**
- AuthService, RoleService, PermissionService
- InventoryService (tính toán current_quantity)
- QualityService, AlertService
- WarehouseService

---

## 📌 KẾT LUẬN

**Đây là một database schema rất tốt cho hệ thống quản lý kho ngũ cốc:**
- ✅ Đủ chi tiết để track batch, quality, location
- ✅ Hỗ trợ multi-warehouse, multi-climate
- ✅ Audit trail đầy đủ
- ✅ Flexibility cao cho các nghiệp vụ phức tạp

**Sẵn sàng để code các Entity và Service!**
