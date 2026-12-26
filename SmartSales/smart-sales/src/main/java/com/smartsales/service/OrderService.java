package com.smartsales.service;

import com.smartsales.entity.Customer;
import com.smartsales.entity.Order;
import com.smartsales.entity.OrderDetail;
import com.smartsales.entity.Product;
import com.smartsales.entity.User;
import com.smartsales.entity.Promotion;

import com.smartsales.repository.CustomerRepository;
import com.smartsales.repository.OrderDetailRepository;
import com.smartsales.repository.OrderRepository;
import com.smartsales.repository.ProductRepository;

import jakarta.transaction.Transactional;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.smartsales.dto.UpdateShippingRequest;
import com.smartsales.dto.CreateOrderRequest;

import com.smartsales.entity.PromotionUsage;
import com.smartsales.repository.PromotionUsageRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final PromotionService promotionService;

    private final PromotionUsageRepository promotionUsageRepository;

    public OrderService(
            OrderRepository orderRepository,
            OrderDetailRepository orderDetailRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            PromotionService promotionService,
            PromotionUsageRepository promotionUsageRepository) {

        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;

        this.promotionService = promotionService;

        this.promotionUsageRepository =
                promotionUsageRepository;
    }

    @Transactional
    public Order createOrder(
            CreateOrderRequest request,
            Authentication authentication) {

        if (request == null ||
                request.getItems() == null ||
                request.getItems().isEmpty()) {

            throw new RuntimeException(
                    "Đơn hàng phải có ít nhất một sản phẩm"
            );
        }

        User currentUser =
                getCurrentUser(authentication);

        String role =
                currentUser.getRole().getName();

        Customer customer;

        if ("CUSTOMER".equals(role)) {

            customer =
                    customerRepository
                            .findByUserId(currentUser.getId())
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Không tìm thấy thông tin Customer"
                                    )
                            );
        }

        else if ("ADMIN".equals(role) ||
                "EMPLOYEE".equals(role)) {

            throw new RuntimeException(
                    "API mua hàng này yêu cầu Customer đăng nhập"
            );
        }

        else {

            throw new RuntimeException(
                    "Role không được phép tạo đơn hàng"
            );
        }

        Order order = new Order();

        order.setCustomer(customer);

        order.setShippingName(
                request.getShippingName()
        );

        order.setShippingPhone(
                request.getShippingPhone()
        );

        order.setShippingAddress(
                request.getShippingAddress()
        );

        order.setShippingNote(
                request.getShippingNote()
        );

        order.setStatus(
                Order.Status.PENDING
        );

        order.setOrderDate(
                LocalDateTime.now()
        );

        order.setTotalAmount(
                BigDecimal.ZERO
        );

        order.setDiscountAmount(
                BigDecimal.ZERO
        );

        order.setPromotionCode(
                null
        );

        order = orderRepository.save(order);

        BigDecimal totalAmount =
                BigDecimal.ZERO;

        BigDecimal eligiblePromotionAmount =
                BigDecimal.ZERO;

        Promotion promotionCandidate = null;

        String promotionCode =
                request.getPromotionCode();

        if (promotionCode != null
                && !promotionCode.trim().isEmpty()) {

            promotionCandidate =
                    promotionService.findByCode(
                            promotionCode
                    );

            if (promotionCandidate == null) {

                throw new RuntimeException(
                        "Mã khuyến mại không tồn tại"
                );
            }
        }

        for (CreateOrderRequest.OrderItemRequest item :
                request.getItems()) {

            if (item.getProductId() == null) {

                throw new RuntimeException(
                        "Product ID không được để trống"
                );
            }

            if (item.getQuantity() == null ||
                    item.getQuantity() <= 0) {

                throw new RuntimeException(
                        "Số lượng sản phẩm phải lớn hơn 0"
                );
            }

            Product product =
                    productRepository
                            .findById(item.getProductId())
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Không tìm thấy sản phẩm với id: "
                                                    + item.getProductId()
                                    )
                            );

            if (product.getStatus() !=
                    Product.Status.ACTIVE) {

                throw new RuntimeException(
                        "Sản phẩm " +
                                product.getName() +
                                " hiện không kinh doanh"
                );
            }

            if (product.getQuantity() <
                    item.getQuantity()) {

                throw new RuntimeException(
                        "Sản phẩm " +
                                product.getName() +
                                " không đủ số lượng trong kho"
                );
            }

            BigDecimal unitPrice =
                    product.getPrice();

            BigDecimal subtotal =
                    unitPrice.multiply(
                            BigDecimal.valueOf(
                                    item.getQuantity()
                            )
                    );

            OrderDetail detail =
                    new OrderDetail();

            detail.setOrder(order);

            detail.setProduct(product);

            detail.setQuantity(
                    item.getQuantity()
            );

            detail.setUnitPrice(
                    unitPrice
            );

            detail.setSubtotal(
                    subtotal
            );

            orderDetailRepository.save(
                    detail
            );

            product.setQuantity(
                    product.getQuantity()
                            - item.getQuantity()
            );

            productRepository.save(
                    product
            );

            totalAmount =
                    totalAmount.add(subtotal);

            if (promotionCandidate != null) {

                Long categoryId = null;

                if (product.getCategory() != null) {

                    categoryId =
                            product.getCategory().getId();
                }

                boolean eligible =
                        promotionService
                                .isPromotionApplicableToProduct(
                                        promotionCandidate,
                                        product.getId(),
                                        categoryId
                                );

                if (eligible) {

                    eligiblePromotionAmount =
                            eligiblePromotionAmount.add(
                                    subtotal
                            );
                }
            }
        }

        Promotion appliedPromotion = null;

        BigDecimal discountAmount =
                BigDecimal.ZERO;

        if (promotionCandidate != null) {

            appliedPromotion =
                    promotionService.validatePromotion(
                            promotionCandidate.getCode(),
                            eligiblePromotionAmount,
                            customer.getId()
                    );

            discountAmount =
                    promotionService.calculateDiscount(
                            appliedPromotion,
                            eligiblePromotionAmount
                    );

            order.setPromotionCode(
                    appliedPromotion.getCode()
            );
        }

        order.setDiscountAmount(
                discountAmount
        );

        BigDecimal finalAmount =
                promotionService.calculateFinalAmount(
                        totalAmount,
                        discountAmount
                );

        order.setTotalAmount(
                finalAmount
        );

        Order savedOrder =
                orderRepository.save(order);

        if (appliedPromotion != null) {

            PromotionUsage usage =
                    new PromotionUsage();

            usage.setPromotion(
                    appliedPromotion
            );

            usage.setCustomer(
                    customer
            );

            usage.setOrder(
                    savedOrder
            );

            promotionUsageRepository.save(
                    usage
            );

            appliedPromotion.setUsedCount(
                    appliedPromotion.getUsedCount() + 1
            );
        }

        return savedOrder;
    }

    public List<Order> getAllOrders(
            Authentication authentication) {

        User currentUser =
                getCurrentUser(authentication);

        String role =
                currentUser.getRole().getName();

        if ("ADMIN".equals(role) ||
                "EMPLOYEE".equals(role)) {

            return orderRepository.findAll();
        }

        if ("CUSTOMER".equals(role)) {

            Customer customer =
                    customerRepository
                            .findByUserId(currentUser.getId())
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Không tìm thấy thông tin Customer"
                                    )
                            );

            return orderRepository
                    .findByCustomerId(
                            customer.getId()
                    );
        }

        throw new RuntimeException(
                "Role không được phép xem đơn hàng"
        );
    }

    public Order getOrderById(
            Long id,
            Authentication authentication) {

        Order order =
                orderRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy đơn hàng với id: "
                                                + id
                                )
                        );

        User currentUser =
                getCurrentUser(authentication);

        String role =
                currentUser.getRole().getName();

        if ("ADMIN".equals(role) ||
                "EMPLOYEE".equals(role)) {

            return order;
        }

        if ("CUSTOMER".equals(role)) {

            Customer customer =
                    customerRepository
                            .findByUserId(currentUser.getId())
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Không tìm thấy thông tin Customer"
                                    )
                            );

            if (!order.getCustomer()
                    .getId()
                    .equals(customer.getId())) {

                throw new RuntimeException(
                        "Bạn không có quyền xem đơn hàng này"
                );
            }

            return order;
        }

        throw new RuntimeException(
                "Bạn không có quyền xem đơn hàng"
        );
    }

    public Order updateOrder(
            Long id,
            Order order) {

        Order existingOrder =
                orderRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy đơn hàng với id: "
                                                + id
                                )
                        );

        if (order.getCustomer() != null &&
                order.getCustomer().getId() != null) {

            Customer customer =
                    customerRepository
                            .findById(
                                    order.getCustomer().getId()
                            )
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Không tìm thấy khách hàng với id: "
                                                    + order.getCustomer().getId()
                                    )
                            );

            existingOrder.setCustomer(customer);
        }

        return orderRepository.save(
                existingOrder
        );
    }

    public void deleteOrder(Long id) {

        if (!orderRepository.existsById(id)) {

            throw new RuntimeException(
                    "Không tìm thấy đơn hàng với id: "
                            + id
            );
        }

        orderRepository.deleteById(id);
    }

    @Transactional
    public Order updateOrderStatus(
            Long id,
            Order.Status newStatus) {

        Order order =
                orderRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy đơn hàng với id: "
                                                + id
                                )
                        );

        Order.Status currentStatus =
                order.getStatus();

        if (newStatus == null) {

            throw new RuntimeException(
                    "Trạng thái mới không được để trống"
            );
        }

        if (currentStatus == newStatus) {

            throw new RuntimeException(
                    "Đơn hàng đã ở trạng thái "
                            + currentStatus
            );
        }

        if (currentStatus ==
                Order.Status.COMPLETED) {

            throw new RuntimeException(
                    "Đơn hàng đã hoàn thành, không thể thay đổi trạng thái"
            );
        }

        if (currentStatus ==
                Order.Status.CANCELLED) {

            throw new RuntimeException(
                    "Đơn hàng đã hủy, không thể thay đổi trạng thái"
            );
        }

        if (currentStatus ==
                Order.Status.PENDING) {

            if (newStatus !=
                    Order.Status.CONFIRMED &&
                    newStatus !=
                            Order.Status.CANCELLED) {

                throw new RuntimeException(
                        "Đơn hàng PENDING chỉ có thể chuyển sang CONFIRMED hoặc CANCELLED"
                );
            }
        }

        if (currentStatus ==
                Order.Status.CONFIRMED) {

            if (newStatus !=
                    Order.Status.PROCESSING &&
                    newStatus !=
                            Order.Status.CANCELLED) {

                throw new RuntimeException(
                        "Đơn hàng CONFIRMED chỉ có thể chuyển sang PROCESSING hoặc CANCELLED"
                );
            }
        }

        if (currentStatus ==
                Order.Status.PROCESSING) {

            if (newStatus !=
                    Order.Status.COMPLETED) {

                throw new RuntimeException(
                        "Đơn hàng PROCESSING chỉ có thể chuyển sang COMPLETED"
                );
            }
        }

        if (newStatus ==
                Order.Status.CANCELLED) {

            restoreProductsToStock(
                    order.getId()
            );
        }

        order.setStatus(
                newStatus
        );

        return orderRepository.save(
                order
        );
    }

    @Transactional
    public Order cancelOrder(
            Long orderId,
            Authentication authentication) {

        User currentUser =
                getCurrentUser(authentication);

        String role =
                currentUser.getRole().getName();

        if (!"CUSTOMER".equals(role)) {

            throw new RuntimeException(
                    "Bạn không có quyền hủy đơn hàng"
            );
        }

        Order order =
                orderRepository.findById(orderId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy đơn hàng với id: "
                                                + orderId
                                )
                        );

        Customer customer =
                customerRepository
                        .findByUserId(currentUser.getId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy thông tin Customer"
                                )
                        );

        if (!order.getCustomer()
                .getId()
                .equals(customer.getId())) {

            throw new RuntimeException(
                    "Bạn không có quyền hủy đơn hàng này"
            );
        }

        if (order.getStatus() != Order.Status.PENDING) {

            throw new RuntimeException(
                    "Chỉ có thể hủy đơn hàng đang chờ xác nhận"
            );
        }

        restoreProductsToStock(
                order.getId()
        );

        order.setStatus(
                Order.Status.CANCELLED
        );

        return orderRepository.save(
                order
        );
    }

    private void restoreProductsToStock(
            Long orderId) {

        List<OrderDetail> orderDetails =
                orderDetailRepository
                        .findByOrderId(orderId);

        for (OrderDetail detail :
                orderDetails) {

            Product product =
                    detail.getProduct();

            product.setQuantity(
                    product.getQuantity()
                            + detail.getQuantity()
            );

            productRepository.save(
                    product
            );
        }
    }

    private User getCurrentUser(
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new RuntimeException(
                    "Bạn chưa đăng nhập"
            );
        }

        Object principal =
                authentication.getPrincipal();

        if (!(principal instanceof User)) {

            throw new RuntimeException(
                    "Không xác định được tài khoản đang đăng nhập"
            );
        }

        return (User) principal;
    }

    @Transactional
    public Order updateShippingInformation(
            Long id,
            UpdateShippingRequest request,
            Authentication authentication) {

        if (request == null) {
            throw new RuntimeException(
                    "Thông tin giao hàng không hợp lệ"
            );
        }

        Order order =
                orderRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy đơn hàng với id: "
                                                + id
                                )
                        );

        User currentUser =
                getCurrentUser(authentication);

        String role =
                currentUser.getRole().getName();

        if ("CUSTOMER".equals(role)) {

            Customer customer =
                    customerRepository
                            .findByUserId(currentUser.getId())
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Không tìm thấy thông tin Customer"
                                    )
                            );

            if (!order.getCustomer()
                    .getId()
                    .equals(customer.getId())) {

                throw new RuntimeException(
                        "Bạn không có quyền chỉnh sửa đơn hàng này"
                );
            }
        }

        if (order.getStatus() != Order.Status.PENDING) {

            throw new RuntimeException(
                    "Chỉ có thể chỉnh sửa thông tin giao hàng khi đơn hàng đang chờ xác nhận"
            );
        }

        if (request.getShippingName() == null ||
                request.getShippingName().trim().isEmpty()) {

            throw new RuntimeException(
                    "Họ tên giao hàng không được để trống"
            );
        }

        if (request.getShippingPhone() == null ||
                request.getShippingPhone().trim().isEmpty()) {

            throw new RuntimeException(
                    "Số điện thoại không được để trống"
            );
        }

        if (request.getShippingAddress() == null ||
                request.getShippingAddress().trim().isEmpty()) {

            throw new RuntimeException(
                    "Địa chỉ giao hàng không được để trống"
            );
        }

        order.setShippingName(
                request.getShippingName().trim()
        );

        order.setShippingPhone(
                request.getShippingPhone().trim()
        );

        order.setShippingAddress(
                request.getShippingAddress().trim()
        );

        order.setShippingNote(
                request.getShippingNote() == null
                        ? ""
                        : request.getShippingNote().trim()
        );

        return orderRepository.save(order);
    }
}