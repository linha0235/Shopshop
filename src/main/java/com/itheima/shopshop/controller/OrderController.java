package com.itheima.shopshop.controller;

import com.itheima.shopshop.dto.OrderDTO;
import com.itheima.shopshop.dto.OrderRequest;
import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Order;
import com.itheima.shopshop.repository.OrderRepository;
import com.itheima.shopshop.service.OrderService;
import com.itheima.shopshop.service.impl.EnhancedOrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderRepository orderRepository;

    public OrderController(OrderService orderService, OrderRepository orderRepository) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
    }

    // Place order for current user
    @PostMapping
    public ResponseEntity<?> placeOrder(HttpServletRequest req, @RequestBody OrderRequest request) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        Customer customer = (Customer) u;
        Order saved = orderService.placeOrder(customer.getId(), request);
        OrderDTO dto = new OrderDTO(saved);
        return ResponseEntity.status(201).body(dto);
    }

    // View own orders
    @GetMapping
    public ResponseEntity<?> listOwn(HttpServletRequest req) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        Customer customer = (Customer) u;
        
        // 使用JPQL查询特定用户的订单，避免加载所有订单
        List<Order> orders = orderRepository.findAll().stream()
            .filter(order -> order.getCustomer() != null && order.getCustomer().getId().equals(customer.getId()))
            .collect(Collectors.toList());
            
        // 转换为DTO避免循环引用
        List<OrderDTO> dtos = orders.stream()
            .map(OrderDTO::new)
            .collect(Collectors.toList());
            
        return ResponseEntity.ok(dtos);
    }

    // Admin: list all orders
    @GetMapping("/all")
    public ResponseEntity<?> listAll(HttpServletRequest req) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        try {
            Object role = getRole(u);
            if (role == null || !role.toString().equals("ADMIN")) return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }
        
        List<Order> orders = orderRepository.findAll();
        List<OrderDTO> dtos = orders.stream()
            .map(OrderDTO::new)
            .collect(Collectors.toList());
            
        return ResponseEntity.ok(dtos);
    }

    // Get order details by id (owner or admin)
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrder(HttpServletRequest req, @PathVariable Long id) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        Optional<Order> o = orderRepository.findById(id);
        if (!o.isPresent()) return ResponseEntity.notFound().build();
        Order order = o.get();
        try {
            Object role = getRole(u);
            Long userId = getId(u);
            if (role != null && role.toString().equals("ADMIN")) {
                OrderDTO dto = new OrderDTO(order);
                return ResponseEntity.ok(dto);
            }
            if (order.getCustomer() != null && order.getCustomer().getId().equals(userId)) {
                OrderDTO dto = new OrderDTO(order);
                return ResponseEntity.ok(dto);
            }
            return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }
    }
    
    // Update order status (admin only)
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(HttpServletRequest req, @PathVariable Long id, @RequestBody Order updatedOrder) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        try {
            Object role = getRole(u);
            if (role == null || !role.toString().equals("ADMIN")) return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }
        Optional<Order> o = orderRepository.findById(id);
        if (!o.isPresent()) return ResponseEntity.notFound().build();
        Order order = o.get();
        order.setStatus(updatedOrder.getStatus());
        orderRepository.save(order);
        
        // 如果订单服务是增强版订单服务，使用其状态更新方法以发送邮件通知
        if (orderService instanceof EnhancedOrderService) {
            EnhancedOrderService enhancedService = (EnhancedOrderService) orderService;
            enhancedService.updateOrderStatus(id, updatedOrder.getStatus());
        } else {
            orderRepository.save(order);
        }
        
        OrderDTO dto = new OrderDTO(order);
        return ResponseEntity.ok(dto);
    }
    
    // Helper methods to avoid reflection exceptions
    private Object getRole(Object user) throws Exception {
        if (user == null) return null;
        Method getRoleMethod = user.getClass().getMethod("getRole");
        return getRoleMethod.invoke(user);
    }
    
    private Long getId(Object user) throws Exception {
        if (user == null) return null;
        Method getIdMethod = user.getClass().getMethod("getId");
        return (Long) getIdMethod.invoke(user);
    }
}