package com.itheima.shopshop.controller;

import com.itheima.shopshop.model.*;
import com.itheima.shopshop.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserActionLogRepository userActionLogRepository;

    public AdminReportController(OrderRepository orderRepository,
                               CustomerRepository customerRepository,
                               ProductRepository productRepository,
                               OrderItemRepository orderItemRepository,
                               UserActionLogRepository userActionLogRepository) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
        this.userActionLogRepository = userActionLogRepository;
    }

    // 销售统计报表
    @GetMapping("/sales")
    public ResponseEntity<?> getSalesReport(HttpServletRequest req,
                                          @RequestParam(required = false) String from,
                                          @RequestParam(required = false) String to) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        try {
            Object role = u.getClass().getMethod("getRole").invoke(u);
            if (role == null || !role.toString().equals("ADMIN")) return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        Instant fromDate = null;
        Instant toDate = null;

        if (from != null && !from.isEmpty()) {
            fromDate = Instant.parse(from);
        }
        if (to != null && !to.isEmpty()) {
            toDate = Instant.parse(to);
        }

        // 获取订单数据
        List<Order> orders = orderRepository.findAll();
        if (fromDate != null) {
            final Instant fromInstant = fromDate; // 使变量为final
            orders = orders.stream()
                .filter(o -> o.getCreatedAt().isAfter(fromInstant) || o.getCreatedAt().equals(fromInstant))
                .collect(Collectors.toList());
        }
        if (toDate != null) {
            final Instant toInstant = toDate; // 使变量为final
            orders = orders.stream()
                .filter(o -> o.getCreatedAt().isBefore(toInstant) || o.getCreatedAt().equals(toInstant))
                .collect(Collectors.toList());
        }

        // 计算统计信息
        long totalOrders = orders.size();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalItems = 0;

        Map<String, Integer> productSales = new HashMap<>();
        Map<String, BigDecimal> productRevenue = new HashMap<>();

        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                totalRevenue = totalRevenue.add(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                totalItems += item.getQuantity();

                // 统计商品销售
                String productName = item.getProduct() != null ? item.getProduct().getName() : "Unknown Product";
                productSales.put(productName, productSales.getOrDefault(productName, 0) + item.getQuantity());
                productRevenue.put(productName, productRevenue.getOrDefault(productName, BigDecimal.ZERO)
                    .add(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))));
            }
        }

        Map<String, Object> report = new HashMap<>();
        report.put("totalOrders", totalOrders);
        report.put("totalRevenue", totalRevenue);
        report.put("totalItems", totalItems);
        report.put("productSales", productSales);
        report.put("productRevenue", productRevenue);

        return ResponseEntity.ok(report);
    }

    // 客户管理 - 获取所有客户
    @GetMapping("/customers")
    public ResponseEntity<?> getCustomers(HttpServletRequest req,
                                        @RequestParam(required = false) String q) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        try {
            Object role = u.getClass().getMethod("getRole").invoke(u);
            if (role == null || !role.toString().equals("ADMIN")) return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        List<Customer> customers = customerRepository.findAll();
        if (q != null && !q.isEmpty()) {
            final String query = q.toLowerCase(); // 使变量为final
            customers = customers.stream()
                .filter(c -> c.getName().toLowerCase().contains(query) ||
                           c.getEmail().toLowerCase().contains(query))
                .collect(Collectors.toList());
        }

        // 转换为简单对象返回，避免循环引用
        List<Object> result = customers.stream().map(c -> {
            return new Object() {
                public Long id = c.getId();
                public String name = c.getName();
                public String email = c.getEmail();
                public String role = c.getRole().toString();
                public String createdAt = c.getCreatedAt().toString();
            };
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    // 客户管理 - 获取客户订单统计
    @GetMapping("/customers/{customerId}/orders")
    public ResponseEntity<?> getCustomerOrders(HttpServletRequest req, @PathVariable Long customerId) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        try {
            Object role = u.getClass().getMethod("getRole").invoke(u);
            if (role == null || !role.toString().equals("ADMIN")) return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        Customer customer = customerRepository.findById(customerId).orElse(null);
        if (customer == null) return ResponseEntity.notFound().build();

        List<Order> orders = orderRepository.findAll().stream()
            .filter(o -> o.getCustomer().getId().equals(customerId))
            .collect(Collectors.toList());

        // 计算客户订单统计
        long orderCount = orders.size();
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                totalSpent = totalSpent.add(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        result.put("orderCount", orderCount);
        result.put("totalSpent", totalSpent);
        result.put("lastOrderDate", orders.isEmpty() ? null : orders.get(orders.size() - 1).getCreatedAt().toString());

        return ResponseEntity.ok(result);
    }

    // 客户行为统计
    @GetMapping("/behavior")
    public ResponseEntity<?> getCustomerBehaviorStats(HttpServletRequest req,
                                                    @RequestParam(required = false) String from,
                                                    @RequestParam(required = false) String to) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        try {
            Object role = u.getClass().getMethod("getRole").invoke(u);
            if (role == null || !role.toString().equals("ADMIN")) return ResponseEntity.status(403).body("Forbidden");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        Instant fromDate = null;
        Instant toDate = null;

        if (from != null && !from.isEmpty()) {
            fromDate = Instant.parse(from);
        }
        if (to != null && !to.isEmpty()) {
            toDate = Instant.parse(to);
        }

        List<UserActionLog> logs = userActionLogRepository.findAll();
        if (fromDate != null) {
            final Instant fromInstant = fromDate; // 使变量为final
            logs = logs.stream()
                .filter(l -> l.getCreatedAt().isAfter(fromInstant) || l.getCreatedAt().equals(fromInstant))
                .collect(Collectors.toList());
        }
        if (toDate != null) {
            final Instant toInstant = toDate; // 使变量为final
            logs = logs.stream()
                .filter(l -> l.getCreatedAt().isBefore(toInstant) || l.getCreatedAt().equals(toInstant))
                .collect(Collectors.toList());
        }

        // 统计用户行为
        long totalActions = logs.size();
        Set<String> uniqueUsers = new HashSet<>();
        Map<String, Integer> userActivity = new HashMap<>();
        Map<String, Integer> pathCounts = new HashMap<>();

        for (UserActionLog log : logs) {
            if (log.getUser() != null) {
                uniqueUsers.add(log.getUser());
                userActivity.put(log.getUser(), userActivity.getOrDefault(log.getUser(), 0) + 1);
            }
            if (log.getPath() != null) {
                pathCounts.put(log.getPath(), pathCounts.getOrDefault(log.getPath(), 0) + 1);
            }
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalActions", totalActions);
        stats.put("uniqueUsers", uniqueUsers.size());
        stats.put("userActivity", userActivity);
        stats.put("pathCounts", pathCounts);

        return ResponseEntity.ok(stats);
    }
}