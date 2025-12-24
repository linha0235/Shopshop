package com.itheima.shopshop.service.impl;

import com.itheima.shopshop.dto.OrderItemRequest;
import com.itheima.shopshop.dto.OrderRequest;
import com.itheima.shopshop.model.*;
import com.itheima.shopshop.repository.OrderRepository;
import com.itheima.shopshop.repository.ProductRepository;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.service.EmailService;
import com.itheima.shopshop.service.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class SimpleOrderService implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final EmailService emailService;

    public SimpleOrderService(OrderRepository orderRepository, ProductRepository productRepository, CustomerRepository customerRepository, EmailService emailService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public Order placeOrder(Long customerId, OrderRequest request) {
        Customer customer = customerRepository.findById(customerId).orElseThrow(() -> new IllegalArgumentException("Customer not found"));
        Order order = new Order();
        order.setCustomer(customer);

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest it : request.getItems()) {
            Product p = productRepository.findById(it.getProductId()).orElseThrow(() -> new IllegalArgumentException("Product not found"));
            if (p.getStock() < it.getQuantity()) throw new IllegalArgumentException("Not enough stock for product " + p.getName());
            p.setStock(p.getStock() - it.getQuantity());
            productRepository.save(p);

            OrderItem oi = new OrderItem();
            oi.setProduct(p);
            oi.setQuantity(it.getQuantity());
            oi.setPrice(p.getPrice());
            oi.setOrder(order);
            order.getItems().add(oi);

            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(it.getQuantity())));
        }

        Order saved = orderRepository.save(order);

        // send email (console) - don't let email failures break order placement
        try {
            emailService.sendOrderConfirmation(customer.getEmail(), saved);
        } catch (Exception e) {
            // Log the error but don't fail the order placement
            System.err.println("Failed to send order confirmation email: " + e.getMessage());
            e.printStackTrace(); // In production, use a proper logger
        }

        return saved;
    }
}

