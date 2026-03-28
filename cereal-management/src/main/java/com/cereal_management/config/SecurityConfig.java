package com.cereal_management.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security Configuration - Cấu hình bảo mật ứng dụng
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        "/",
                        "/home",
                        "/login",
                        "/login-old",
                        "/about",
                        "/publicProduct",
                        "/products/public",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/uploads/**"
                ).permitAll()

                .requestMatchers(
                        "/profile",
                        "/profile/**",
                        "/change-password",
                        "/notifications",
                        "/notifications/**",
                        "/notification",
                        "/notification/**"
                )
                    .hasAnyRole("ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_STAFF", "PARTNER")
                .requestMatchers("/dashboard")
                    .hasAnyRole("ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_STAFF", "PARTNER")
                .requestMatchers("/report", "/api/report/**")
                    .hasRole("WAREHOUSE_MANAGER")
                .requestMatchers("/weather/**", "/api/weather/**")
                    .hasAnyRole("ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_STAFF", "PARTNER")
                .requestMatchers("/inventory/**")
                    .hasAnyRole("WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")
                .requestMatchers("/import/**")
                    .hasAnyRole("WAREHOUSE_MANAGER", "WAREHOUSE_STAFF", "PARTNER")
                .requestMatchers(
                        "/export",
                        "/export/"
                )
                    .hasAnyRole("PARTNER", "WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")
                .requestMatchers(
                        "/export/create",
                        "/export/draft",
                        "/export/submit",
                        "/export/*/edit"
                )
                    .hasRole("PARTNER")
                .requestMatchers(
                        "/exports/*",
                        "/exports/*/cancel"
                )
                    .hasAnyRole("PARTNER", "WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")
                .requestMatchers("/export/**", "/exports/**")
                    .hasAnyRole("WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")
                .requestMatchers("/api/exports/management/summary")
                    .hasAnyRole("WAREHOUSE_MANAGER", "WAREHOUSE_STAFF", "PARTNER")
                .requestMatchers("/api/exports/**")
                    .hasRole("WAREHOUSE_MANAGER")
                .requestMatchers("/audit-logs", "/audit-logs/**")
                    .hasAnyRole("ADMIN", "WAREHOUSE_MANAGER")
                .requestMatchers("/settings/audit-logs", "/settings/audit-logs/**")
                    .hasAnyRole("ADMIN", "WAREHOUSE_MANAGER")
                .requestMatchers("/settings/**")
                    .hasRole("ADMIN")
                .requestMatchers("/register/**")
                    .hasRole("ADMIN")
                .requestMatchers("/warehouses/**")
                    .hasAnyRole("WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")
                .requestMatchers("/storage-locations/**", "/api/locations/**")
                    .hasAnyRole("WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")

                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/manager/**").hasAnyRole("ADMIN", "WAREHOUSE_MANAGER")
                .requestMatchers("/staff/**").hasAnyRole("ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_STAFF")
                .requestMatchers("/partner/**").hasRole("PARTNER")

                .anyRequest().authenticated()
            )

            .formLogin(login -> login
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/home", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )

            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout=true")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedHandler((request, response, accessDeniedException) -> response.sendRedirect("/home"))
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

