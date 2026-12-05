package com.abes.hrmspayroll.config;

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
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/health").permitAll()
                        // Salary structures: ADMIN and HR only
                        .requestMatchers("/api/payroll/salary-structures/**").hasAnyRole("ADMIN", "HR")
                        // Payroll generation, approval, status updates, and reports: ADMIN and HR only
                        .requestMatchers(HttpMethod.POST, "/api/payroll/generate", "/api/payroll/generate-bulk").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.PUT, "/api/payroll/*/approve", "/api/payroll/*/pay").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.PATCH, "/api/payroll/*/status").hasAnyRole("ADMIN", "HR")
                        .requestMatchers(HttpMethod.GET, "/api/payroll", "/api/payroll/pending", "/api/payroll/month/**", "/api/payroll/reports/**")
                                .hasAnyRole("ADMIN", "HR")
                        // Employee self-service + ADMIN/HR endpoints (ownership verified in controller/service)
                        .requestMatchers(HttpMethod.GET, "/api/payroll/employee/**", "/api/payroll/*")
                                .hasAnyRole("ADMIN", "HR", "EMPLOYEE")
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    public String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated()) ? auth.getName() : "system";
    }

    /**
     * Prevents an EMPLOYEE from viewing another employee's payroll history or downloading their payslip.
     */
    public void verifyEmployeeAccess(int targetEmployeeId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return;
        }
        boolean privileged = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(r -> r.equals("ROLE_ADMIN") || r.equals("ROLE_HR"));
        if (privileged) {
            return;
        }
        String username = auth.getName();
        if (username != null && username.toLowerCase().startsWith("emp")) {
            try {
                int loggedInEmpId = Integer.parseInt(username.substring(3));
                if (loggedInEmpId != targetEmployeeId) {
                    throw new AccessDeniedException(
                            "Access denied: Employee #" + loggedInEmpId + " cannot view salary or payslip data for Employee #" + targetEmployeeId);
                }
            } catch (NumberFormatException ignored) {
                throw new AccessDeniedException("Invalid employee principal format");
            }
        }
    }
}
