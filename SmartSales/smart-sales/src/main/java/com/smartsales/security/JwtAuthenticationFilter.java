package com.smartsales.security;

import com.smartsales.entity.User;
import com.smartsales.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Locale;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtService jwtService;

    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository
    ) {

        this.jwtService = jwtService;

        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader =
                request.getHeader("Authorization");

        if (
                authHeader == null ||
                        !authHeader.startsWith("Bearer ")
        ) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        String token =
                authHeader.substring(7);

        try {

            if (
                    !jwtService.isTokenValid(token)
            ) {

                SecurityContextHolder.clearContext();

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }

            String usernameOrEmail =
                    jwtService.extractUsername(token);

            if (
                    usernameOrEmail != null
                            &&
                            SecurityContextHolder
                                    .getContext()
                                    .getAuthentication()
                                    == null
            ) {

                User user =
                        userRepository
                                .findByEmail(
                                        usernameOrEmail
                                )
                                .orElseGet(() ->
                                        userRepository
                                                .findByUsername(
                                                        usernameOrEmail
                                                )
                                                .orElse(null)
                                );

                if (user == null) {

                    System.err.println(
                            "========== JWT ERROR =========="
                    );

                    System.err.println(
                            "Không tìm thấy User với email/username: "
                                    + usernameOrEmail
                    );

                    System.err.println(
                            "Request: "
                                    + request.getMethod()
                                    + " "
                                    + request.getRequestURI()
                    );

                    System.err.println(
                            "================================"
                    );

                    SecurityContextHolder.clearContext();

                    filterChain.doFilter(
                            request,
                            response
                    );

                    return;
                }

                if (
                        user.getStatus()
                                == User.Status.LOCKED
                ) {

                    SecurityContextHolder.clearContext();

                    response.setStatus(
                            HttpServletResponse.SC_UNAUTHORIZED
                    );

                    response.setContentType(
                            "application/json"
                    );

                    response.setCharacterEncoding(
                            "UTF-8"
                    );

                    response.getWriter().write(
                            """
                            {
                                "message": "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên."
                            }
                            """
                    );

                    return;
                }

                if (
                        user.getRole() == null
                                ||
                                user.getRole().getName() == null
                ) {

                    System.err.println(
                            "========== JWT ROLE ERROR =========="
                    );

                    System.err.println(
                            "User ID: "
                                    + user.getId()
                    );

                    System.err.println(
                            "Email: "
                                    + user.getEmail()
                    );

                    System.err.println(
                            "User không có Role."
                    );

                    System.err.println(
                            "===================================="
                    );

                    SecurityContextHolder.clearContext();

                    filterChain.doFilter(
                            request,
                            response
                    );

                    return;
                }

                String roleName =
                        user.getRole()
                                .getName()
                                .trim()
                                .toUpperCase(
                                        Locale.ROOT
                                );

                SimpleGrantedAuthority authority =
                        new SimpleGrantedAuthority(
                                "ROLE_" + roleName
                        );

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                user,
                                null,
                                Collections.singletonList(
                                        authority
                                )
                        );

                SecurityContextHolder
                        .getContext()
                        .setAuthentication(
                                authentication
                        );

                System.out.println(
                        "========== JWT AUTH =========="
                );

                System.out.println(
                        "User ID: "
                                + user.getId()
                );

                System.out.println(
                        "Email: "
                                + user.getEmail()
                );

                System.out.println(
                        "Role: "
                                + roleName
                );

                System.out.println(
                        "Authority: ROLE_"
                                + roleName
                );

                System.out.println(
                        "Request: "
                                + request.getMethod()
                                + " "
                                + request.getRequestURI()
                );

                System.out.println(
                        "=============================="
                );
            }

        } catch (Exception e) {

            SecurityContextHolder.clearContext();

            System.err.println(
                    "========== JWT AUTHENTICATION ERROR =========="
            );

            System.err.println(
                    "Request: "
                            + request.getMethod()
                            + " "
                            + request.getRequestURI()
            );

            System.err.println(
                    "Error type: "
                            + e.getClass().getName()
            );

            System.err.println(
                    "Message: "
                            + e.getMessage()
            );

            e.printStackTrace();

            System.err.println(
                    "==============================================="
            );
        }

        filterChain.doFilter(
                request,
                response
        );
    }
}