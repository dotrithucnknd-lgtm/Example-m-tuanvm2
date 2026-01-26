# 🎯 DbContext & ApiContext - Hướng Dẫn Sử Dụng

## 📦 Tổng Quan

Hệ thống đã được trang bị với các context khác nhau để quản lý Database, API, và Request một cách tập trung:

## 🏗️ Kiến Trúc Context

### 1. **DbContext** - Quản Lý Database
Cung cấp các phương thức để thao tác với database một cách an toàn.

#### Các phương thức chính:
```java
// Lưu entity mới hoặc cập nhật
dbContext.save(user);

// Tìm entity theo ID
User user = dbContext.find(User.class, 1L);

// Kiểm tra entity có tồn tại
boolean exists = dbContext.exists(User.class, 1L);

// Xóa entity
dbContext.delete(user);
dbContext.deleteById(User.class, 1L);

// Làm mới entity từ database
dbContext.refresh(user);

// Kiểm tra kết nối database
boolean connected = dbContext.isConnected();

// Lấy thông tin
String info = dbContext.getDbContextInfo();
```

#### Ví dụ sử dụng:
```java
@Service
public class UserService {
    @Autowired
    private DbContext dbContext;
    
    public User createUser(User user) {
        return dbContext.save(user);
    }
    
    public User getUserById(Long id) {
        return dbContext.find(User.class, id);
    }
    
    public void deleteUser(Long id) {
        dbContext.deleteById(User.class, id);
    }
}
```

---

### 2. **ApiContext** - Quản Lý API & User Session
Lưu trữ thông tin về user hiện tại, session, và response của API.

#### Các phương thức chính:
```java
// Khởi tạo từ session
apiContext.initializeFromSession();

// Lấy thông tin user
Long userId = apiContext.getCurrentUserId();
String username = apiContext.getCurrentUsername();
String roles = apiContext.getUserRoles();

// Kiểm tra xác thực
boolean authenticated = apiContext.isAuthenticated();

// Kiểm tra role
boolean isAdmin = apiContext.hasRole("ADMIN");
boolean hasAny = apiContext.hasAnyRole("ADMIN", "MANAGER");

// Lấy thông tin request
String ip = apiContext.getClientIp();
String method = apiContext.getRequestMethod();
String path = apiContext.getRequestPath();
String userAgent = apiContext.getUserAgent();

// Quản lý context data
apiContext.putData("key", value);
Object data = apiContext.getData("key");
apiContext.removeData("key");
apiContext.clearData();

// Quản lý API Response
ApiContext.ApiResponse response = apiContext.getApiResponse();
response.setStatusCode(200);
response.setMessage("Success");
response.setData(data);
response.addMetadata("total", 100);
```

#### Ví dụ sử dụng:
```java
@Controller
public class UserController {
    @Autowired
    private ApiContext apiContext;
    
    @GetMapping("/profile")
    public String getProfile(Model model) {
        // Khởi tạo context
        apiContext.initializeFromSession();
        
        // Kiểm tra xác thực
        if (!apiContext.isAuthenticated()) {
            return "redirect:/auth/login";
        }
        
        // Lấy thông tin user
        Long userId = apiContext.getCurrentUserId();
        String username = apiContext.getCurrentUsername();
        
        model.addAttribute("userId", userId);
        model.addAttribute("username", username);
        
        return "profile";
    }
}
```

---

### 3. **AppContext** - Quản Lý Cấu Hình Ứng Dụng
Lưu trữ thông tin cấu hình toàn cầu của ứng dụng.

#### Các phương thức chính:
```java
// Lấy thông tin ứng dụng
String appName = appContext.getAppName();
String version = appContext.getAppVersion();
int port = appContext.getServerPort();
String contextPath = appContext.getContextPath();

// Lấy thông tin database
String dbUrl = appContext.getDatabaseUrl();
String hibernateDdl = appContext.getHibernateDdlAuto();

// Uptime
long uptimeMs = appContext.getUptime();
long uptimeSeconds = appContext.getUptimeSeconds();

// Thông tin
String appInfo = appContext.getAppInfo();
String dbInfo = appContext.getDatabaseInfo();
```

---

### 4. **RequestContext** - Quản Lý HTTP Request
Cung cấp thông tin chi tiết về HTTP request hiện tại.

#### Các phương thức chính:
```java
// Headers
Map<String, String> headers = requestContext.getHeaders();
String header = requestContext.getHeader("Content-Type");

// Parameters
Map<String, String[]> params = requestContext.getParameters();
String param = requestContext.getParameter("id");

// Request body
String body = requestContext.getRequestBody();

// Content type
String contentType = requestContext.getContentType();

// Session attributes
Map<String, Object> sessionAttrs = requestContext.getSessionAttributes();

// Kiểm tra AJAX
boolean isAjax = requestContext.isAjaxRequest();

// Thông tin
String info = requestContext.getRequestInfo();
```

---

### 5. **ContextManager** - Quản Lý Tất Cả Context
Điểm truy cập duy nhất cho tất cả các context.

```java
@Autowired
private ContextManager contextManager;

// Lấy các context
DbContext db = contextManager.getDbContext();
ApiContext api = contextManager.getApiContext();
AppContext app = contextManager.getAppContext();
RequestContext request = contextManager.getRequestContext();

// Khởi tạo API context
contextManager.initializeApiContext();

// Lấy toàn bộ info
String allInfo = contextManager.getAllContextInfo();
```

---

## 🛠️ ContextUtils - Utility Shortcuts

Để sử dụng dễ hơn, bạn có thể dùng `ContextUtils`:

```java
import com.cereal_management.util.ContextUtils;

// Thay vì:
@Autowired private ContextManager contextManager;
DbContext dbContext = contextManager.getDbContext();

// Bạn có thể dùng:
ContextUtils.db();
ContextUtils.api();
ContextUtils.app();
ContextUtils.request();

// Các shortcut tiện dụng
Long userId = ContextUtils.getCurrentUserId();
String username = ContextUtils.getCurrentUsername();
boolean authenticated = ContextUtils.isAuthenticated();
boolean hasRole = ContextUtils.hasRole("ADMIN");
String clientIp = ContextUtils.getClientIp();
ContextUtils.logRequest(); // Log tất cả context info
```

---

## 🔄 ContextInterceptor

Tự động khởi tạo ApiContext cho mỗi request:

```java
@Component
public class ContextInterceptor implements HandlerInterceptor {
    
    @Override
    public boolean preHandle(HttpServletRequest request, 
                            HttpServletResponse response, 
                            Object handler) throws Exception {
        contextManager.initializeApiContext();
        System.out.println("🔍 " + apiContext.getApiContextInfo());
        return true;
    }
}
```

---

## 📊 Status Page

Truy cập `/status` để xem trạng thái ứng dụng:

```
http://localhost:8080/status
```

Các trang con:
- `/status` - Trang chính với thông tin tổng hợp
- `/status/db` - Kiểm tra database
- `/status/api` - Kiểm tra API

---

## 💻 Ví Dụ Thực Tế

### Ví dụ 1: Tạo User với DbContext

```java
@Service
public class UserService {
    @Autowired
    private DbContext dbContext;
    
    @Transactional
    public User createUser(String username, String password) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setStatus("ACTIVE");
        
        // Lưu vào database
        return dbContext.save(user);
    }
}
```

### Ví dụ 2: Kiểm tra Authorization với ApiContext

```java
@Controller
public class DashboardController {
    @Autowired
    private ApiContext apiContext;
    
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Khởi tạo context từ session
        apiContext.initializeFromSession();
        
        // Kiểm tra xác thực
        if (!apiContext.isAuthenticated()) {
            return "redirect:/auth/login";
        }
        
        // Kiểm tra role
        if (!apiContext.hasRole("ADMIN") && !apiContext.hasRole("MANAGER")) {
            return "redirect:/access-denied";
        }
        
        // Lấy thông tin user
        model.addAttribute("username", apiContext.getCurrentUsername());
        model.addAttribute("roles", apiContext.getUserRoles());
        model.addAttribute("ip", apiContext.getClientIp());
        
        return "dashboard";
    }
}
```

### Ví dụ 3: Tạo REST API Response

```java
@RestController
@RequestMapping("/api/users")
public class UserApiController {
    @Autowired
    private ApiContext apiContext;
    @Autowired
    private DbContext dbContext;
    
    @GetMapping("/{id}")
    public Map<String, Object> getUser(@PathVariable Long id) {
        apiContext.initializeFromSession();
        
        // Kiểm tra quyền
        if (!apiContext.isAuthenticated()) {
            apiContext.getApiResponse().setStatusCode(401);
            apiContext.getApiResponse().setMessage("Unauthorized");
            return apiContext.getApiResponse().getMetadata();
        }
        
        // Lấy user từ database
        User user = dbContext.find(User.class, id);
        
        // Tạo response
        ApiContext.ApiResponse response = apiContext.getApiResponse();
        response.setStatusCode(200);
        response.setMessage("Success");
        response.setData(user);
        response.addMetadata("timestamp", System.currentTimeMillis());
        
        return response.getMetadata();
    }
}
```

---

## 🔐 Best Practices

1. **Luôn khởi tạo ApiContext** trước khi sử dụng:
   ```java
   apiContext.initializeFromSession();
   ```

2. **Kiểm tra xác thực** trước khi truy cập thông tin user:
   ```java
   if (apiContext.isAuthenticated()) {
       // Safe to access user info
   }
   ```

3. **Sử dụng DbContext** thay vì Repository trực tiếp khi cần:
   ```java
   // Tốt
   dbContext.save(user);
   
   // Không tốt (bypass context control)
   userRepository.save(user);
   ```

4. **Log request info** để debug:
   ```java
   ContextUtils.logRequest();
   ```

5. **Kiểm tra kết nối database** khi cần:
   ```java
   if (!dbContext.isConnected()) {
       // Handle connection error
   }
   ```

---

## 📁 Cấu Trúc Thư Mục

```
src/main/java/com/cereal_management/
├── context/
│   ├── DbContext.java           # Quản lý database
│   ├── ApiContext.java          # Quản lý API & user
│   ├── AppContext.java          # Quản lý cấu hình ứng dụng
│   ├── RequestContext.java      # Quản lý HTTP request
│   └── ContextManager.java      # Quản lý tất cả context
├── interceptor/
│   └── ContextInterceptor.java  # Khởi tạo context
├── util/
│   └── ContextUtils.java        # Utility shortcuts
└── config/
    └── WebConfig.java           # Cấu hình Web MVC
```

---

## 🎯 Tiếp Theo

1. ✅ Sử dụng DbContext trong tất cả service
2. ✅ Sử dụng ApiContext để kiểm tra quyền
3. ✅ Thêm logging với ContextInterceptor
4. ✅ Tạo API response consistent với ApiContext.ApiResponse
5. ✅ Monitor ứng dụng với Status Page

---

**Phiên Bản:** 1.0.0  
**Cập Nhật:** Tháng 1, 2026
