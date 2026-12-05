package com.abes.hrmsdatabase.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${hrms.security.admin.username:admin}")
    private String adminUsername;

    @Value("${hrms.security.admin.password:admin123}")
    private String adminPassword;

    @Value("${hrms.security.hr.username:hr}")
    private String hrUsername;

    @Value("${hrms.security.hr.password:hr123}")
    private String hrPassword;

    @Value("${hrms.security.employee.default-password:emp123}")
    private String employeeDefaultPassword;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        return username -> {
            if (adminUsername.equalsIgnoreCase(username)) {
                return User.withUsername(adminUsername)
                        .password(encoder.encode(adminPassword))
                        .roles("ADMIN", "HR")
                        .build();
            }
            if (hrUsername.equalsIgnoreCase(username)) {
                return User.withUsername(hrUsername)
                        .password(encoder.encode(hrPassword))
                        .roles("HR")
                        .build();
            }
            if (username != null && username.toLowerCase().matches("^emp\\d+$")) {
                return User.withUsername(username.toLowerCase())
                        .password(encoder.encode(employeeDefaultPassword))
                        .roles("EMPLOYEE")
                        .build();
            }
            throw new UsernameNotFoundException("Unknown HRMS user: " + username);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Swagger / OpenAPI & health endpoints
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/health").permitAll()
                        // Preserve backward compatibility with existing PeopleDesk /v1/user/** endpoints
                        .requestMatchers("/v1/user/**").permitAll()
                        // Employee REST APIs
                        .requestMatchers(HttpMethod.POST, "/api/employees/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.PUT, "/api/employees/**").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.DELETE, "/api/employees/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/employees").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.GET, "/api/employees/{empid}").hasAnyRole("ADMIN", "HR", "EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/api/employees/**").hasAnyRole("ADMIN", "HR")
                        // Attendance REST APIs
                        .requestMatchers(HttpMethod.POST, "/api/attendance/mark", "/api/attendance/check-in", "/api/attendance/check-out")
                                .hasAnyRole("ADMIN", "HR", "EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/api/attendance/employee/**").hasAnyRole("ADMIN", "HR", "EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/api/attendance/**").hasAnyRole("ADMIN", "HR")
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    /**
     * Ensures that an authenticated EMPLOYEE user can only access or mark their own employeeId record.
     */
    public void verifyEmployeeAccess(int targetEmployeeId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return;
        }
        boolean isAdminOrHr = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN") || role.equals("ROLE_HR"));
        if (isAdminOrHr) {
            return;
        }
        String username = auth.getName();
        if (username != null && username.toLowerCase().startsWith("emp")) {
            try {
                int loggedInEmpId = Integer.parseInt(username.substring(3));
                if (loggedInEmpId != targetEmployeeId) {
                    throw new AccessDeniedException(
                            "Access denied: Employee #" + loggedInEmpId + " cannot access records for Employee #" + targetEmployeeId);
                }
            } catch (NumberFormatException ignored) {
                throw new AccessDeniedException("Invalid employee principal format");
            }
        }
    }
}
