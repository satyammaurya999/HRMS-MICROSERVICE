package com.example.hrmsapigateway.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AcceptEncodingFilter extends OncePerRequestFilter {

    private static final String ACCEPT_ENCODING = "Accept-Encoding";
    private static final String SUPPORTED_ENCODINGS = "gzip, deflate";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        HttpServletRequest wrappedRequest = new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                if (ACCEPT_ENCODING.equalsIgnoreCase(name)) {
                    return SUPPORTED_ENCODINGS;
                }
                return super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                if (ACCEPT_ENCODING.equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(SUPPORTED_ENCODINGS));
                }
                return super.getHeaders(name);
            }
        };
        filterChain.doFilter(wrappedRequest, response);
    }
}
