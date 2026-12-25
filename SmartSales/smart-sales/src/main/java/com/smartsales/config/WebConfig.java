package com.smartsales.config;

import com.smartsales.entity.Customer;
import com.smartsales.entity.Role;
import com.smartsales.entity.User;
import com.smartsales.repository.CustomerRepository;
import com.smartsales.repository.RoleRepository;
import com.smartsales.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.LocalDateTime;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String ADMIN_FULL_NAME = "Lù Văn Thành -Admin";
    private static final String ADMIN_EMAIL = "admin@gmail.com";
    private static final String ADMIN_PHONE = "0362314489";
    private static final String ADMIN_PASSWORD = "admin123";

    @Bean
    public CommandLineRunner createDefaultAdmin(
            RoleRepository roleRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            Role adminRole = roleRepository.findAll().stream()
                    .filter(role -> "ADMIN".equalsIgnoreCase(role.getName()))
                    .findFirst()
                    .orElseGet(() -> {
                        Role role = new Role();
                        role.setName("ADMIN");
                        role.setDescription("Quản trị viên hệ thống");
                        role.setCreatedAt(LocalDateTime.now());
                        return roleRepository.save(role);
                    });

            User admin = userRepository.findByEmail(ADMIN_EMAIL)
                    .orElseGet(() -> {
                        User user = new User();
                        user.setUsername(ADMIN_EMAIL);
                        user.setEmail(ADMIN_EMAIL);
                        user.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
                        user.setFullName(ADMIN_FULL_NAME);
                        user.setRole(adminRole);
                        user.setStatus(User.Status.ACTIVE);
                        user.setCreatedAt(LocalDateTime.now());
                        return userRepository.save(user);
                    });

            boolean changed = false;
            if (!ADMIN_FULL_NAME.equals(admin.getFullName())) {
                admin.setFullName(ADMIN_FULL_NAME);
                changed = true;
            }
            if (!ADMIN_EMAIL.equals(admin.getUsername())) {
                admin.setUsername(ADMIN_EMAIL);
                changed = true;
            }
            if (admin.getRole() == null
                    || !("ADMIN".equalsIgnoreCase(admin.getRole().getName()))) {
                admin.setRole(adminRole);
                changed = true;
            }
            if (admin.getStatus() != User.Status.ACTIVE) {
                admin.setStatus(User.Status.ACTIVE);
                changed = true;
            }
            if (!passwordEncoder.matches(ADMIN_PASSWORD, admin.getPassword())) {
                admin.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
                changed = true;
            }
            if (changed) {
                userRepository.save(admin);
            }

            Customer customer = customerRepository.findByUserId(admin.getId())
                    .orElseGet(() -> {
                        Customer newCustomer = new Customer();
                        newCustomer.setUser(admin);
                        newCustomer.setCreatedAt(LocalDateTime.now());
                        return newCustomer;
                    });

            if (!ADMIN_PHONE.equals(customer.getPhone())) {
                customer.setPhone(ADMIN_PHONE);
                customerRepository.save(customer);
            }
        };
    }

    // =========================================================
    // CHO PHÉP TRÌNH DUYỆT TRUY CẬP ẢNH
    //
    // URL:
    // http://localhost:8080/uploads/ten-anh.jpg
    //
    // sẽ lấy file từ:
    // smart-sales/uploads/ten-anh.jpg
    // =========================================================

    @Override
    public void addResourceHandlers(
            ResourceHandlerRegistry registry) {

        registry
                .addResourceHandler("/uploads/**")
                .addResourceLocations(
                        "file:uploads/"
                );
    }
}