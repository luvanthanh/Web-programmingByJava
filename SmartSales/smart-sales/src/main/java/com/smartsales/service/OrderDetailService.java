package com.smartsales.service;

import com.smartsales.entity.Order;
import com.smartsales.entity.OrderDetail;
import com.smartsales.entity.Product;
import com.smartsales.repository.OrderDetailRepository;
import com.smartsales.repository.OrderRepository;
import com.smartsales.repository.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderDetailService {

    private final OrderDetailRepository orderDetailRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderDetailService(
            OrderDetailRepository orderDetailRepository,
            OrderRepository orderRepository,
            ProductRepository productRepository) {

        this.orderDetailRepository = orderDetailRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    public OrderDetail createOrderDetail(OrderDetail orderDetail) {

        if (orderDetail.getQuantity() == null ||
                orderDetail.getQuantity() <= 0) {

            throw new RuntimeException(
                    "Số lượng sản phẩm phải lớn hơn 0"
            );
        }

        orderRepository.findById(
                orderDetail.getOrder().getId()
        ).orElseThrow(() ->
                new RuntimeException(
                        "Không tìm thấy đơn hàng với id: "
                                + orderDetail.getOrder().getId()
                )
        );

        Product product = productRepository.findById(
                orderDetail.getProduct().getId()
        ).orElseThrow(() ->
                new RuntimeException(
                        "Không tìm thấy sản phẩm với id: "
                                + orderDetail.getProduct().getId()
                )
        );

        if (product.getStatus() != Product.Status.ACTIVE) {

            throw new RuntimeException(
                    "Sản phẩm hiện không hoạt động"
            );
        }

        if (product.getQuantity() < orderDetail.getQuantity()) {

            throw new RuntimeException(
                    "Sản phẩm không đủ số lượng trong kho. " +
                            "Tồn kho: " + product.getQuantity() +
                            ", yêu cầu: " + orderDetail.getQuantity()
            );
        }

        product.setQuantity(
                product.getQuantity() - orderDetail.getQuantity()
        );

        productRepository.save(product);

        BigDecimal unitPrice = product.getPrice();

        orderDetail.setUnitPrice(unitPrice);

        BigDecimal subtotal =
                unitPrice.multiply(
                        BigDecimal.valueOf(
                                orderDetail.getQuantity()
                        )
                );

        orderDetail.setSubtotal(subtotal);

        OrderDetail savedOrderDetail =
                orderDetailRepository.save(orderDetail);

        updateOrderTotal(
                orderDetail.getOrder().getId()
        );

        return savedOrderDetail;
    }

    public List<OrderDetail> getAllOrderDetails() {

        return orderDetailRepository.findAll();
    }

    public OrderDetail getOrderDetailById(Long id) {

        return orderDetailRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy chi tiết đơn hàng với id: " + id
                        )
                );
    }

    public List<OrderDetail> getOrderDetailsByOrderId(Long orderId) {

        return orderDetailRepository.findByOrderId(orderId);
    }

    @Transactional
    public OrderDetail updateOrderDetail(
            Long id,
            OrderDetail orderDetail) {

        OrderDetail existingOrderDetail =
                orderDetailRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy chi tiết đơn hàng với id: " + id
                                )
                        );

        if (orderDetail.getQuantity() == null ||
                orderDetail.getQuantity() <= 0) {

            throw new RuntimeException(
                    "Số lượng sản phẩm phải lớn hơn 0"
            );
        }

        Long oldOrderId =
                existingOrderDetail.getOrder().getId();

        Order order = orderRepository.findById(
                orderDetail.getOrder().getId()
        ).orElseThrow(() ->
                new RuntimeException(
                        "Không tìm thấy đơn hàng với id: "
                                + orderDetail.getOrder().getId()
                )
        );

        Product newProduct = productRepository.findById(
                orderDetail.getProduct().getId()
        ).orElseThrow(() ->
                new RuntimeException(
                        "Không tìm thấy sản phẩm với id: "
                                + orderDetail.getProduct().getId()
                )
        );

        if (newProduct.getStatus() != Product.Status.ACTIVE) {

            throw new RuntimeException(
                    "Sản phẩm hiện không hoạt động"
            );
        }

        Product oldProduct =
                existingOrderDetail.getProduct();

        int oldQuantity =
                existingOrderDetail.getQuantity();

        int newQuantity =
                orderDetail.getQuantity();

        if (oldProduct.getId().equals(newProduct.getId())) {

            int difference =
                    newQuantity - oldQuantity;

            if (difference > 0) {

                if (newProduct.getQuantity() < difference) {

                    throw new RuntimeException(
                            "Sản phẩm không đủ số lượng trong kho. " +
                                    "Tồn kho: " + newProduct.getQuantity() +
                                    ", cần thêm: " + difference
                    );
                }

                newProduct.setQuantity(
                        newProduct.getQuantity() - difference
                );
            }

            else if (difference < 0) {

                newProduct.setQuantity(
                        newProduct.getQuantity() + Math.abs(difference)
                );
            }

            productRepository.save(newProduct);
        }

        else {

            oldProduct.setQuantity(
                    oldProduct.getQuantity() + oldQuantity
            );

            productRepository.save(oldProduct);

            if (newProduct.getQuantity() < newQuantity) {

                throw new RuntimeException(
                        "Sản phẩm mới không đủ số lượng trong kho. " +
                                "Tồn kho: " + newProduct.getQuantity() +
                                ", yêu cầu: " + newQuantity
                );
            }

            newProduct.setQuantity(
                    newProduct.getQuantity() - newQuantity
            );

            productRepository.save(newProduct);
        }

        BigDecimal unitPrice =
                newProduct.getPrice();

        existingOrderDetail.setOrder(order);
        existingOrderDetail.setProduct(newProduct);
        existingOrderDetail.setQuantity(newQuantity);
        existingOrderDetail.setUnitPrice(unitPrice);

        BigDecimal subtotal =
                unitPrice.multiply(
                        BigDecimal.valueOf(newQuantity)
                );

        existingOrderDetail.setSubtotal(subtotal);

        OrderDetail savedOrderDetail =
                orderDetailRepository.save(existingOrderDetail);

        updateOrderTotal(oldOrderId);

        if (!oldOrderId.equals(order.getId())) {
            updateOrderTotal(order.getId());
        }

        return savedOrderDetail;
    }

    @Transactional
    public void deleteOrderDetail(Long id) {

        OrderDetail existingOrderDetail =
                orderDetailRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy chi tiết đơn hàng với id: " + id
                                )
                        );

        Long orderId =
                existingOrderDetail.getOrder().getId();

        Product product =
                existingOrderDetail.getProduct();

        int quantity =
                existingOrderDetail.getQuantity();

        product.setQuantity(
                product.getQuantity() + quantity
        );

        productRepository.save(product);

        orderDetailRepository.delete(existingOrderDetail);

        updateOrderTotal(orderId);
    }

    private void updateOrderTotal(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy đơn hàng với id: " + orderId
                        )
                );

        List<OrderDetail> details =
                orderDetailRepository.findByOrderId(orderId);

        BigDecimal total = BigDecimal.ZERO;

        for (OrderDetail detail : details) {

            if (detail.getSubtotal() != null) {
                total = total.add(detail.getSubtotal());
            }
        }

        order.setTotalAmount(total);

        orderRepository.save(order);
    }
}