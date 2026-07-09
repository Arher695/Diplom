package com.example.storagecloud4.config;

import com.example.storagecloud4.util.AppLogger;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * HTTP Request Logging Filter
 * Логирует все входящие HTTP запросы
 */
@Component
@Order(1)
public class RequestLoggingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        long startTime = System.currentTimeMillis();
        
        Map<String, String> headers = new HashMap<>();
        httpRequest.getHeaderNames().asIterator()
            .forEachRemaining(headerName -> headers.put(headerName, httpRequest.getHeader(headerName)));
        
        AppLogger.logHttpRequest(
            httpRequest.getMethod(),
            httpRequest.getRequestURI(),
            headers,
            httpRequest.getQueryString()
        );
        
        try {
            chain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            
            AppLogger.logHttpResponse(
                httpRequest.getMethod(),
                httpRequest.getRequestURI(),
                httpResponse.getStatus(),
                Map.of("X-Response-Time", duration + "ms"),
                null
            );
        }
    }
}
