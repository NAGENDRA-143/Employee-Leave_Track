package org.example.axiotechxleavehub.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

import org.example.axiotechxleavehub.dto.ApiResponse;
import org.example.axiotechxleavehub.entity.Employee;
import org.example.axiotechxleavehub.enums.AccountStatus;
import org.example.axiotechxleavehub.enums.RegistrationStatus;
import org.example.axiotechxleavehub.repository.EmployeeRepository;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final EmployeeRepository employeeRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            writeUnauthorized(request, response, "Invalid or missing JWT token");
            return;
        }

        try {

            UUID employeeId = jwtService.extractEmployeeId(token);

            if (SecurityContextHolder.getContext().getAuthentication() == null) {

                Employee employee = employeeRepository
                        .findByIdAndIsDeletedFalse(employeeId)
                        .orElse(null);

                if (employee == null) {
                    writeUnauthorized(request, response, "Invalid JWT token");
                    return;
                }

                if (!jwtService.isAccessTokenValid(token, employee)) {
                    writeUnauthorized(request, response, "Invalid or expired JWT token");
                    return;
                }

                if (employee.getRegistrationStatus() != RegistrationStatus.APPROVED
                        || employee.getAccountStatus() != AccountStatus.ACTIVE) {

                    writeUnauthorized(request, response, "Employee account is not active");
                    return;
                }

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                employee.getId(),
                                null,
                                List.of(new SimpleGrantedAuthority(
                                        "ROLE_" + employee.getRole().name()))
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request));

                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }

        } catch (JwtException | IllegalArgumentException ex) {

            writeUnauthorized(request, response, "Invalid or expired JWT token");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(
            HttpServletRequest request,
            HttpServletResponse response,
            String message) throws IOException {

        SecurityContextHolder.clearContext();

        ApiResponse<Void> apiResponse = ApiResponse.error(401, message);

        apiResponse.setPath(request.getRequestURI());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }
}