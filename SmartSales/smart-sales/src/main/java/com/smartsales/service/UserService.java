package com.smartsales.service;

import com.smartsales.entity.Role;
import com.smartsales.entity.User;
import com.smartsales.repository.RoleRepository;
import com.smartsales.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getAllEmployees() {

        return userRepository
                .findByRole_NameInOrderByCreatedAtDesc(
                        List.of("ADMIN", "EMPLOYEE")
                );
    }

    public User getUserById(Long id) {

        return userRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy User"
                        )
                );
    }

    public User createUser(User user) {

        validateUser(user, true);

        String email = user.getEmail()
                .trim()
                .toLowerCase();

        if (userRepository.existsByEmail(email)) {

            throw new RuntimeException(
                    "Email đã tồn tại"
            );
        }

        Role role =
                findEmployeeRole(
                        getRoleName(user)
                );

        user.setEmail(email);

        user.setUsername(email);

        user.setFullName(
                user.getFullName().trim()
        );

        user.setRole(role);

        user.setPassword(
                passwordEncoder.encode(
                        user.getPassword()
                )
        );

        if (user.getStatus() == null) {

            user.setStatus(
                    User.Status.ACTIVE
            );
        }

        user.setCreatedAt(
                LocalDateTime.now()
        );

        return userRepository.save(user);
    }

    public User updateUser(
            Long id,
            User user) {

        User existing =
                getUserById(id);

        validateUser(user, false);

        String email =
                user.getEmail()
                        .trim()
                        .toLowerCase();

        if (!existing.getEmail()
                .equalsIgnoreCase(email)
                && userRepository.existsByEmail(email)) {

            throw new RuntimeException(
                    "Email đã tồn tại"
            );
        }

        existing.setEmail(email);

        existing.setUsername(email);

        existing.setFullName(
                user.getFullName().trim()
        );

        existing.setRole(
                findEmployeeRole(
                        getRoleName(user)
                )
        );

        if (user.getStatus() != null) {

            existing.setStatus(
                    user.getStatus()
            );
        }

        if (user.getPassword() != null
                && !user.getPassword()
                .trim()
                .isEmpty()) {

            existing.setPassword(
                    passwordEncoder.encode(
                            user.getPassword()
                    )
            );
        }

        return userRepository.save(existing);
    }

    public void deleteUser(Long id) {

        User existing =
                getUserById(id);

        String roleName =
                existing.getRole() == null
                        ? ""
                        : existing.getRole()
                        .getName();

        if ("CUSTOMER".equalsIgnoreCase(
                roleName)) {

            throw new RuntimeException(
                    "Không thể xóa tài khoản khách hàng tại đây"
            );
        }

        if ("ADMIN".equalsIgnoreCase(roleName)
                && existing.getRole() != null) {

            long count =
                    userRepository
                            .countByRole_Id(
                                    existing.getRole().getId()
                            );

            if (count <= 1) {

                throw new RuntimeException(
                        "Không thể xóa ADMIN cuối cùng của hệ thống"
                );
            }
        }

        userRepository.delete(existing);
    }

    private void validateUser(
            User user,
            boolean creating) {

        if (user == null) {

            throw new RuntimeException(
                    "Dữ liệu User không hợp lệ"
            );
        }

        if (user.getEmail() == null
                || user.getEmail()
                .trim()
                .isEmpty()) {

            throw new RuntimeException(
                    "Email không được để trống"
            );
        }

        if (user.getFullName() == null
                || user.getFullName()
                .trim()
                .isEmpty()) {

            throw new RuntimeException(
                    "Họ tên không được để trống"
            );
        }

        if (creating
                && (user.getPassword() == null
                || user.getPassword()
                .trim()
                .isEmpty())) {

            throw new RuntimeException(
                    "Mật khẩu không được để trống"
            );
        }

        if (!user.getEmail()
                .trim()
                .matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
                )) {

            throw new RuntimeException(
                    "Email không hợp lệ"
            );
        }

        if (user.getRole() == null
                || user.getRole().getName() == null
                || user.getRole()
                .getName()
                .trim()
                .isEmpty()) {

            throw new RuntimeException(
                    "Role không được để trống"
            );
        }
    }

    private String getRoleName(User user) {

        return user.getRole()
                .getName()
                .trim()
                .toUpperCase();
    }

    private Role findEmployeeRole(
            String roleName) {

        if (!"ADMIN".equals(roleName)
                && !"EMPLOYEE".equals(roleName)) {

            throw new RuntimeException(
                    "Chỉ được sử dụng role ADMIN hoặc EMPLOYEE"
            );
        }

        return roleRepository
                .findAll()
                .stream()
                .filter(role ->
                        role.getName() != null
                                && role.getName()
                                .equalsIgnoreCase(
                                        roleName
                                )
                )
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy role: "
                                        + roleName
                        )
                );
    }
}