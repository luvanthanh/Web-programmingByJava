package com.smartsales.config;

import com.smartsales.security.JwtAuthenticationFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthenticationFilter;

        public SecurityConfig(
                JwtAuthenticationFilter jwtAuthenticationFilter) {

                this.jwtAuthenticationFilter =
                        jwtAuthenticationFilter;
        }

        @Bean
        public PasswordEncoder passwordEncoder() {

                return new BCryptPasswordEncoder();
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                HttpSecurity http) throws Exception {

                http

                        .csrf(csrf ->
                                csrf.disable()
                        )

                        .cors(cors -> {
                        })

                        .sessionManagement(session ->
                                session.sessionCreationPolicy(
                                        SessionCreationPolicy.STATELESS
                                )
                        )

                        .authorizeHttpRequests(auth -> auth

                                .requestMatchers(
                                        HttpMethod.OPTIONS,
                                        "/**"
                                )
                                .permitAll()

                                .dispatcherTypeMatchers(
                                        DispatcherType.ASYNC,
                                        DispatcherType.ERROR
                                )
                                .permitAll()

                                .requestMatchers(
                                        "/api/auth/**"
                                )
                                .permitAll()

                                .requestMatchers(
                                        "/api/users/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        "/api/roles/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/products/manage/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/products/**"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/products/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/products/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/products/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/categories/**"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/categories/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/categories/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/categories/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/promotions/validate"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/promotions"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/promotions"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/promotions/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/promotions/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/customers/me"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/customers/me"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/customers/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/customers/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/customers/me/password"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/customers/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/customers/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/orders/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE",
                                        "CUSTOMER"
                                )

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/orders/**"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.PATCH,
                                        "/api/orders/*/cancel"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.PATCH,
                                        "/api/orders/*/status"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/orders/*/shipping"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/orders/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/orders/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/order-details/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE",
                                        "CUSTOMER"
                                )

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/order-details/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/order-details/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/order-details/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/statistics/top-products"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/statistics/**"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/uploads/**"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/upload/product-image"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/upload/product-images"
                                )
                                .hasAnyRole(
                                        "ADMIN",
                                        "EMPLOYEE"
                                )

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/reviews/product/*"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/reviews/product/*/summary"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/reviews/product/*/rating-distribution"
                                )
                                .permitAll()

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/reviews/product/*/can-review"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/reviews/product/*/my-review"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/reviews/product/**"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.PUT,
                                        "/api/reviews/product/**"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/reviews/*/media"
                                )
                                .hasRole("CUSTOMER")

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/reviews/media/**"
                                )
                                .hasRole("CUSTOMER")

                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/chat/conversations"
                                        )
                                        .hasRole("CUSTOMER")

                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/chat/conversations/current"
                                        )
                                        .hasRole("CUSTOMER")

                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/chat/conversations/my"
                                        )
                                        .hasRole("CUSTOMER")

                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/chat/conversations/*/messages"
                                        )
                                        .hasAnyRole(
                                                "CUSTOMER",
                                                "EMPLOYEE"
                                        )

                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/chat/conversations/*/messages"
                                        )
                                        .hasAnyRole(
                                                "CUSTOMER",
                                                "EMPLOYEE"
                                        )

                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/chat/conversations/*/close"
                                        )
                                        .hasAnyRole(
                                                "CUSTOMER",
                                                "EMPLOYEE"
                                        )

                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/chat/staff/inbox"
                                        )
                                        .hasRole("EMPLOYEE")

                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/api/chat/staff/conversations/*"
                                        )
                                        .hasRole("EMPLOYEE")

                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/chat/staff/conversations/*/accept"
                                        )
                                        .hasRole("EMPLOYEE")

                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/api/chat/staff/presence"
                                        )
                                        .hasRole("EMPLOYEE")

                                        .requestMatchers(HttpMethod.POST, "/api/ai/chat").hasRole("CUSTOMER")

                                .anyRequest()
                                .authenticated()
                        )

                        .addFilterBefore(
                                jwtAuthenticationFilter,
                                UsernamePasswordAuthenticationFilter.class
                        );

                return http.build();
        }
}