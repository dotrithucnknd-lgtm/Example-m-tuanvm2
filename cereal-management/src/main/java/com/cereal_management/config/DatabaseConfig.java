package com.cereal_management.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Database Configuration Class
 * Cấu hình kết nối cơ sở dữ liệu cho ứng dụng
 * 
 * Spring Boot 3.x tự động cấu hình DataSource từ application.properties
 */
@Configuration
@EnableTransactionManagement
public class DatabaseConfig {
    // Spring Boot tự động cấu hình DataSource từ application.properties
    // Không cần định nghĩa DataSource bean thủ công
}
