# Fall2026-SWP391.SE1976-G5

## Chay tren localhost

### 1. Yeu cau
- Java 17
- Maven 3.9+
- SQL Server (local)

### 2. Tao database
1. Tao DB moi tren SQL Server, vi du: `DB_version2`.
2. Khong can chay tung script roi rac nua.
3. App se tu dong bootstrap DB rong bang file duy nhat:
- File: `cereal-management/src/main/resources/db/app-init.sql`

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

Neu DB vua tao va con rong, app se tu dong:
- tao schema
- ap migration/cleanup can thiet
- seed du lieu local de test full chuc nang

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
- Script hop nhat `app-init.sql` la diem vao duy nhat cho local setup.
- DB rong se duoc bootstrap tu dong khi app khoi dong lan dau.
