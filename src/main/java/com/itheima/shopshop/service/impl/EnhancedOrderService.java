package com.itheima.shopshop.service.impl;

import com.itheima.shopshop.dto.OrderItemRequest;
import com.itheima.shopshop.dto.OrderRequest;
import com.itheima.shopshop.model.*;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.repository.OrderRepository;
import com.itheima.shopshop.repository.ProductRepository;
import com.itheima.shopshop.service.EmailService;
import com.itheima.shopshop.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Primary
public class EnhancedOrderService implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final EmailService emailService;

    @Autowired
    private JavaMailSender mailSender;

    public EnhancedOrderService(OrderRepository orderRepository, ProductRepository productRepository, 
                               CustomerRepository customerRepository, EmailService emailService) {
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
        order.setStatus("待处理"); // 设置初始状态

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

        // send order confirmation email
        try {
            emailService.sendOrderConfirmation(customer.getEmail(), saved);
        } catch (Exception e) {
            // Log the error but don't fail the order placement
            System.err.println("Failed to send order confirmation email: " + e.getMessage());
            e.printStackTrace(); // In production, use a proper logger
        }

        return saved;
    }

    /**
     * 更新订单状态并发送状态变更通知邮件
     */
    public Order updateOrderStatus(Long orderId, String newStatus) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found"));
        
        String oldStatus = order.getStatus();
        order.setStatus(newStatus);
        
        Order updatedOrder = orderRepository.save(order);
        
        // 如果订单状态发生了变化，发送状态变更通知邮件
        if (!newStatus.equals(oldStatus)) {
            sendStatusChangeNotification(updatedOrder, oldStatus, newStatus);
        }
        
        return updatedOrder;
    }

    /**
     * 发送订单状态变更通知邮件
     */
    private void sendStatusChangeNotification(Order order, String oldStatus, String newStatus) {
        if (order.getCustomer() == null || order.getCustomer().getEmail() == null) {
            System.err.println("无法发送状态变更通知：订单客户邮箱为空");
            return;
        }

        try {
            String customerEmail = order.getCustomer().getEmail();
            
            // 创建状态变更通知邮件
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(customerEmail);
            message.setSubject("订单状态更新 - ShopShop");
            
            String content = buildStatusChangeContent(order, oldStatus, newStatus);
            message.setText(content);
            
            mailSender.send(message);
            
            System.out.println("订单状态变更通知邮件已发送至: " + customerEmail);
        } catch (Exception e) {
            System.err.println("发送订单状态变更通知邮件失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String buildStatusChangeContent(Order order, String oldStatus, String newStatus) {
        StringBuilder content = new StringBuilder();
        content.append("尊敬的客户，您好！\n\n");
        content.append("您的订单状态已更新，详情如下：\n\n");
        content.append("订单号：").append(order.getId()).append("\n");
        content.append("原状态：").append(oldStatus != null ? oldStatus : "未知").append("\n");
        content.append("新状态：").append(newStatus != null ? newStatus : "未知").append("\n");
        content.append("更新时间：").append(java.time.Instant.now().toString()).append("\n\n");
        
        if (order.getItems() != null && !order.getItems().isEmpty()) {
            content.append("订单商品：\n");
            for (int i = 0; i < order.getItems().size(); i++) {
                OrderItem item = order.getItems().get(i);
                if (item.getProduct() != null) {
                    content.append("  ").append(i + 1).append(". ")
                           .append(item.getProduct().getName())
                           .append(" x ").append(item.getQuantity())
                           .append("\n");
                }
            }
        }
        
        // 根据新状态提供不同的说明
        switch (newStatus) {
            case "已确认":
                content.append("\n您的订单已确认，我们将尽快为您准备商品！\n");
                break;
            case "已发货":
                content.append("\n您的订单已发货，请注意查收！\n");
                break;
            case "已完成":
                content.append("\n您的订单已完成，感谢您的购买！\n");
                break;
            case "已取消":
                content.append("\n很抱歉，您的订单已被取消。\n");
                break;
            default:
                content.append("\n订单状态已更新，请关注后续进展。\n");
                break;
        }
        
        content.append("\n如需更多信息，请登录您的账户查看订单详情。\n\n");
        content.append("此邮件为系统自动发送，请勿回复。");
        
        return content.toString();
    }
}