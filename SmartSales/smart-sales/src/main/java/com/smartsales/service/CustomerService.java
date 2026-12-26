 package com.smartsales.service;

import com.smartsales.dto.ChangePasswordRequest;
import com.smartsales.dto.CustomerAdminResponse;
import com.smartsales.dto.CustomerAdminUpdateRequest;
import com.smartsales.dto.CustomerOrderSummaryResponse;
import com.smartsales.dto.CustomerOrderProductResponse;
import com.smartsales.dto.CustomerProfileResponse;
import com.smartsales.dto.CustomerReviewMediaResponse;
import com.smartsales.entity.Customer;
import com.smartsales.entity.User;
import com.smartsales.entity.Review;
import com.smartsales.entity.ReviewMedia;
import com.smartsales.repository.CustomerRepository;
import com.smartsales.repository.OrderRepository;
import com.smartsales.repository.UserRepository;
import com.smartsales.repository.ReviewRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final OrderRepository orderRepository;

    private final ReviewRepository reviewRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            PasswordEncoder passwordEncoder,
            ReviewRepository reviewRepository
    ) {

        this.customerRepository =
                customerRepository;

        this.userRepository =
                userRepository;

        this.orderRepository =
                orderRepository;

        this.passwordEncoder =
                passwordEncoder;

        this.reviewRepository =
                reviewRepository;
    }

    public List<CustomerAdminResponse> getAllCustomers() {

        return customerRepository.findAll()
                .stream()
                .map(this::convertToAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerAdminResponse getCustomerById(
            Long id
    ) {

        Customer customer =
                customerRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy Customer với ID: "
                                                + id
                                )
                        );

        CustomerAdminResponse response =
                convertToAdminResponse(
                        customer
                );

        Map<Long, Review> reviewByOrderDetailId =
                new HashMap<>();

        reviewRepository
                .findByCustomerId(id)
                .forEach(review -> {

                    if (
                            review.getOrderDetail() != null
                                    && review.getOrderDetail().getId() != null
                    ) {

                        reviewByOrderDetailId.put(
                                review.getOrderDetail().getId(),
                                review
                        );
                    }
                });

        List<CustomerOrderSummaryResponse> orders =
                orderRepository
                        .findByCustomerId(id)
                        .stream()
                        .map(order -> {

                            int productQuantity = 0;

                            if (
                                    order.getOrderDetails() != null
                            ) {

                                productQuantity =
                                        order.getOrderDetails()
                                                .stream()
                                                .mapToInt(detail ->
                                                        detail.getQuantity() != null
                                                                ? detail.getQuantity()
                                                                : 0
                                                )
                                                .sum();
                            }

                            List<CustomerOrderProductResponse> products =
                                    new java.util.ArrayList<>();

                            if (
                                    order.getOrderDetails() != null
                            ) {

                                for (
                                        var detail :
                                        order.getOrderDetails()
                                ) {

                                    if (
                                            detail.getProduct() == null
                                    ) {
                                        continue;
                                    }

                                    Long productId =
                                            detail.getProduct().getId();

                                    String productName =
                                            detail.getProduct().getName();

                                    Integer quantity =
                                            detail.getQuantity();

                                    Long orderDetailId =
                                            detail.getId();

                                    boolean reviewed = false;

                                    Integer rating = null;

                                    String comment = null;

                                    List<CustomerReviewMediaResponse> reviewMedia =
                                            new java.util.ArrayList<>();

                                    if (
                                            order.getStatus()
                                                    == com.smartsales.entity.Order.Status.COMPLETED
                                    ) {

                                        Review review =
                                                reviewByOrderDetailId.get(
                                                        orderDetailId
                                                );

                                        if (
                                                review != null
                                        ) {

                                            reviewed = true;

                                            rating =
                                                    review.getRating();

                                            comment =
                                                    review.getComment();

                                            if (
                                                    review.getMedia() != null
                                            ) {

                                                for (
                                                        ReviewMedia media :
                                                        review.getMedia()
                                                ) {

                                                    if (
                                                            media == null
                                                    ) {
                                                        continue;
                                                    }

                                                    reviewMedia.add(
                                                            new CustomerReviewMediaResponse(

                                                                    media.getId(),

                                                                    media.getMediaType(),

                                                                    media.getFileUrl(),

                                                                    media.getFileName(),

                                                                    media.getFileSize(),

                                                                    media.getMimeType(),

                                                                    media.getDurationSeconds(),

                                                                    media.getDisplayOrder()

                                                            )
                                                    );
                                                }
                                            }
                                        }
                                    }

                                    products.add(
                                            new CustomerOrderProductResponse(

                                                    detail.getId(),

                                                    productId,

                                                    productName,

                                                    quantity,

                                                    reviewed,

                                                    rating,

                                                    comment,

                                                    reviewMedia

                                            )
                                    );
                                }
                            }

                            return new CustomerOrderSummaryResponse(

                                    order.getId(),

                                    order.getOrderDate(),

                                    productQuantity,

                                    order.getTotalAmount(),

                                    order.getStatus() != null
                                            ? order.getStatus().name()
                                            : null,

                                    products

                            );

                        })
                        .toList();

        response.setOrders(
                orders
        );

        return response;
    }

    public CustomerProfileResponse getMyProfile(
            Long userId
    ) {

        User user =
                getUserById(
                        userId
                );

        Customer customer =
                customerRepository
                        .findByUserId(userId)
                        .orElse(null);

        Long customerId = null;

        String phone = "";

        String address = "";

        if (customer != null) {

            customerId =
                    customer.getId();

            phone =
                    customer.getPhone() != null
                            ? customer.getPhone()
                            : "";

            address =
                    customer.getAddress() != null
                            ? customer.getAddress()
                            : "";
        }

        return new CustomerProfileResponse(

                user.getId(),

                customerId,

                user.getUsername(),

                user.getEmail(),

                user.getFullName(),

                phone,

                address,

                user.getRole() != null
                        ? user.getRole().getName()
                        : null,

                user.getStatus() != null
                        ? user.getStatus().name()
                        : null,

                user.getCreatedAt()
        );
    }

    public CustomerProfileResponse updateMyProfile(
            Long userId,
            CustomerProfileResponse request
    ) {

        User user =
                getUserById(
                        userId
                );

        if (
                request.getFullName() == null ||
                        request.getFullName()
                                .trim()
                                .isEmpty()
        ) {

            throw new RuntimeException(
                    "Họ và tên không được để trống."
            );
        }

        user.setFullName(
                request.getFullName()
                        .trim()
        );

        userRepository.save(
                user
        );

        Customer customer =
                customerRepository
                        .findByUserId(userId)
                        .orElse(null);

        if (customer == null) {

            customer =
                    new Customer();

            customer.setUser(
                    user
            );
        }

        customer.setPhone(

                request.getPhone() != null
                        ? request.getPhone().trim()
                        : ""
        );

        customer.setAddress(

                request.getAddress() != null
                        ? request.getAddress().trim()
                        : ""
        );

        customerRepository.save(
                customer
        );

        return getMyProfile(
                userId
        );
    }

    public void changeMyPassword(
            Long userId,
            ChangePasswordRequest request
    ) {

        User user =
                getUserById(
                        userId
                );

        if (
                request.getCurrentPassword() == null ||
                        request.getCurrentPassword()
                                .trim()
                                .isEmpty()
        ) {

            throw new RuntimeException(
                    "Vui lòng nhập mật khẩu hiện tại."
            );
        }

        if (
                request.getNewPassword() == null ||
                        request.getNewPassword()
                                .trim()
                                .isEmpty()
        ) {

            throw new RuntimeException(
                    "Vui lòng nhập mật khẩu mới."
            );
        }

        if (
                request.getConfirmPassword() == null ||
                        request.getConfirmPassword()
                                .trim()
                                .isEmpty()
        ) {

            throw new RuntimeException(
                    "Vui lòng xác nhận mật khẩu mới."
            );
        }

        if (
                request.getNewPassword()
                        .length() < 6
        ) {

            throw new RuntimeException(
                    "Mật khẩu mới phải có ít nhất 6 ký tự."
            );
        }

        if (
                !request.getNewPassword()
                        .equals(
                                request.getConfirmPassword()
                        )
        ) {

            throw new RuntimeException(
                    "Mật khẩu xác nhận không khớp."
            );
        }

        if (
                !passwordEncoder.matches(
                        request.getCurrentPassword(),
                        user.getPassword()
                )
        ) {

            throw new RuntimeException(
                    "Mật khẩu hiện tại không đúng."
            );
        }

        if (
                passwordEncoder.matches(
                        request.getNewPassword(),
                        user.getPassword()
                )
        ) {

            throw new RuntimeException(
                    "Mật khẩu mới không được trùng mật khẩu hiện tại."
            );
        }

        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()
                )
        );

        userRepository.save(
                user
        );
    }

    private User getUserById(
            Long userId
    ) {

        return userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy tài khoản."
                        )
                );
    }

    public Customer createCustomer(
            Customer customer
    ) {

        return customerRepository.save(
                customer
        );
    }

    @Transactional
    public CustomerAdminResponse updateCustomer(
            Long id,
            CustomerAdminUpdateRequest request
    ) {

        Customer existingCustomer =
                customerRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy Customer với ID: "
                                                + id
                                )
                        );

        User user =
                existingCustomer.getUser();

        if (user == null) {

            throw new RuntimeException(
                    "Khách hàng chưa được liên kết với tài khoản."
            );
        }

        if (
                request.getFullName() == null ||
                        request.getFullName()
                                .trim()
                                .isEmpty()
        ) {

            throw new RuntimeException(
                    "Họ và tên không được để trống."
            );
        }

        if (
                request.getStatus() == null ||
                        request.getStatus()
                                .trim()
                                .isEmpty()
        ) {

            throw new RuntimeException(
                    "Trạng thái không được để trống."
            );
        }

        String status =
                request.getStatus()
                        .trim()
                        .toUpperCase();

        if (
                !status.equals("ACTIVE") &&
                        !status.equals("LOCKED")
        ) {

            throw new RuntimeException(
                    "Trạng thái không hợp lệ. " +
                            "Admin chỉ được chọn Hoạt động hoặc Đã khóa."
            );
        }

        user.setFullName(
                request.getFullName()
                        .trim()
        );

        user.setStatus(
                User.Status.valueOf(
                        status
                )
        );

        existingCustomer.setPhone(

                request.getPhone() != null
                        ? request.getPhone().trim()
                        : ""
        );

        userRepository.save(
                user
        );

        Customer savedCustomer =
                customerRepository.save(
                        existingCustomer
                );

        return convertToAdminResponse(
                savedCustomer
        );
    }

    public void deleteCustomer(
            Long id
    ) {

        Customer customer =
                customerRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy Customer với ID: "
                                                + id
                                )
                        );

        customerRepository.delete(
                customer
        );
    }

    private CustomerAdminResponse convertToAdminResponse(
            Customer customer
    ) {

        User user =
                customer.getUser();

        return new CustomerAdminResponse(

                customer.getId(),

                user != null
                        ? user.getId()
                        : null,

                user != null
                        ? user.getUsername()
                        : "",

                user != null
                        ? user.getEmail()
                        : "",

                user != null
                        ? user.getFullName()
                        : "",

                customer.getPhone() != null
                        ? customer.getPhone()
                        : "",

                user != null &&
                        user.getRole() != null
                        ? user.getRole().getName()
                        : "",

                user != null &&
                        user.getStatus() != null
                        ? user.getStatus().name()
                        : "",

                customer.getCreatedAt()
        );
    }
}

