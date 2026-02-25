# Fall2026-SWP391.SE1976-G5

## Chay tren localhost

### 1. Yeu cau
- Java 17
- Maven 3.9+
- SQL Server (local)

### 2. Tao database
1. Tao DB moi tren SQL Server, vi du: `DB_version2`.
2. Chay script schema:
- File: `cereal-management/src/main/resources/db/schema.sql`
3. Chay script seed local:
- File: `cereal-management/src/main/resources/db/seed-local.sql`

### 3. Cau hinh ket noi DB
Ung dung doc bien moi truong (co default):
- `DB_URL` (default: `jdbc:sqlserver://localhost:1433;databaseName=DB_version2;encrypt=false;trustServerCertificate=true`)
- `DB_USERNAME` (default: `sa`)
- `DB_PASSWORD` (default: `123`)

PowerShell (vi du):
```powershell
$env:DB_URL="jdbc:sqlserver://localhost:1433;databaseName=DB_version2;encrypt=false;trustServerCertificate=true"
$env:DB_USERNAME="sa"
$env:DB_PASSWORD="123"
```

### 4. Khoi dong backend
```powershell
cd cereal-management
mvn spring-boot:run
```

Ung dung chay tai: `http://localhost:8080`

### Tai khoan local de test nhanh (dang nhap bang Gmail)
- `admin@gmail.com` / `admin123` (ADMIN)
- `manager@gmail.com` / `manager123` (WAREHOUSE_MANAGER)
- `staff@gmail.com` / `staff123` (WAREHOUSE_STAFF)

## Phan quyen Import/Export
- `IMPORT` (`/import/**`): `ADMIN`, `WAREHOUSE_MANAGER`, `WAREHOUSE_STAFF`
- `EXPORT` (`/export/**`, `/exports/**`): `ADMIN`, `WAREHOUSE_MANAGER`, `WAREHOUSE_STAFF`
- `EXPORT API` (`/api/exports/**`): `ADMIN`, `WAREHOUSE_MANAGER`

Neu user chua duoc gan role trong bang `USER_ROLE`, he thong mac dinh quyen `WAREHOUSE_STAFF` de co the thao tac local.

## Ghi chu
- Script schema da duoc dong bo bo sung bang `IMPORT_ORDER`, `IMPORT_DETAIL` va thu tu tao bang Export de chay DB moi khong loi FK.
- `seed-local.sql` da co du lieu kho/san pham/doi tac/ton kho mau de test import-export end-to-end.
