package com.itheima.shopshop.controller;

import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Order;
import com.itheima.shopshop.model.OrderItem;
import com.itheima.shopshop.model.UserActionLog;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.repository.OrderRepository;
import com.itheima.shopshop.repository.UserActionLogRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMethod;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final UserActionLogRepository logRepository;

    public AdminController(OrderRepository orderRepository, CustomerRepository customerRepository, UserActionLogRepository logRepository) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.logRepository = logRepository;
    }

    private boolean isAdmin(HttpServletRequest req) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return false;
        try { 
            Object role = u.getClass().getMethod("getRole").invoke(u); 
            String roleStr = role != null ? role.toString() : "";
            // 检查角色是否为ADMIN（可能带或不带ROLE_前缀）
            return "ADMIN".equals(roleStr) || "ROLE_ADMIN".equals(roleStr);
        } catch (Exception e) { 
            return false; 
        }
    }

    // paged and filterable orders
    @GetMapping("/orders")
    public ResponseEntity<?> listOrders(HttpServletRequest req, Integer page, Integer size, Long customerId, String from, String to) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        int p = page == null || page < 0 ? 0 : page;
        int s = size == null || size <= 0 ? 20 : size;

        Instant f = null, t = null;
        try { if (from != null) f = Instant.parse(from); if (to != null) t = Instant.parse(to); } catch (DateTimeParseException e) { return ResponseEntity.badRequest().body("Invalid date format. Use ISO-8601."); }

        List<Order> all = orderRepository.findAll();
        // filter
        final Instant ff = f;
        final Instant tt = t;
        final Long cid = customerId;
        List<Order> filtered = all.stream().filter(o -> {
            if (cid != null && (o.getCustomer() == null || !cid.equals(o.getCustomer().getId()))) return false;
            Instant c = o.getCreatedAt();
            if (ff != null && c.isBefore(ff)) return false;
            if (tt != null && c.isAfter(tt)) return false;
            return true;
        }).collect(Collectors.toList());

        int total = filtered.size();
        int fromIndex = Math.min(p * s, total);
        int toIndex = Math.min(fromIndex + s, total);
        List<Order> pageContent = filtered.subList(fromIndex, toIndex);

        Map<String,Object> resp = new HashMap<>();
        // Convert to DTO-friendly maps to avoid JPA lazy-loading / circular reference issues during JSON serialization
        List<Map<String,Object>> dtoContent = pageContent.stream().map(o -> {
            Map<String,Object> m = new HashMap<>();
            m.put("id", o.getId());
            m.put("createdAt", o.getCreatedAt());
            m.put("status", o.getStatus());
            if (o.getCustomer() != null) {
                Map<String,Object> cm = new HashMap<>();
                cm.put("id", o.getCustomer().getId());
                cm.put("name", o.getCustomer().getName());
                cm.put("email", o.getCustomer().getEmail());
                m.put("customer", cm);
            } else {
                m.put("customer", null);
            }
            List<Map<String,Object>> items = o.getItems().stream().map(it -> {
                Map<String,Object> im = new HashMap<>();
                if (it.getProduct() != null) {
                    im.put("productId", it.getProduct().getId());
                    im.put("productName", it.getProduct().getName());
                } else {
                    im.put("productId", null);
                    im.put("productName", null);
                }
                im.put("price", it.getPrice());
                im.put("quantity", it.getQuantity());
                return im;
            }).collect(Collectors.toList());
            m.put("items", items);
            return m;
        }).collect(Collectors.toList());
        resp.put("content", dtoContent);
        resp.put("page", p);
        resp.put("size", s);
        resp.put("totalElements", total);
        resp.put("totalPages", (int) Math.ceil((double) total / s));
        return ResponseEntity.ok(resp);
    }
    
    // Get order details by id (admin only)
    @GetMapping("/orders/{id}")
    public ResponseEntity<?> getOrder(HttpServletRequest req, @PathVariable Long id) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        return orderRepository.findById(id)
            .map(o -> {
                // convert to DTO map
                Map<String,Object> m = new HashMap<>();
                m.put("id", o.getId());
                m.put("createdAt", o.getCreatedAt());
                m.put("status", o.getStatus());
                if (o.getCustomer() != null) {
                    Map<String,Object> cm = new HashMap<>();
                    cm.put("id", o.getCustomer().getId());
                    cm.put("name", o.getCustomer().getName());
                    cm.put("email", o.getCustomer().getEmail());
                    m.put("customer", cm);
                } else {
                    m.put("customer", null);
                }
                List<Map<String,Object>> items = o.getItems().stream().map(it -> {
                    Map<String,Object> im = new HashMap<>();
                    if (it.getProduct() != null) {
                        im.put("productId", it.getProduct().getId());
                        im.put("productName", it.getProduct().getName());
                    } else {
                        im.put("productId", null);
                        im.put("productName", null);
                    }
                    im.put("price", it.getPrice());
                    im.put("quantity", it.getQuantity());
                    return im;
                }).collect(Collectors.toList());
                m.put("items", items);
                return ResponseEntity.ok(m);
            })
            .orElse(ResponseEntity.notFound().build());
    }

    // customers with simple pagination
    @GetMapping("/customers")
    public ResponseEntity<?> listCustomers(HttpServletRequest req, Integer page, Integer size, String q) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        int p = page == null || page < 0 ? 0 : page;
        int s = size == null || size <= 0 ? 50 : size;
        List<Customer> all = customerRepository.findAll();
        
        // 过滤客户
        final String query = q != null ? q.toLowerCase() : null;
        List<Customer> filtered;
        if (query == null || query.isEmpty()) {
            filtered = all;
        } else {
            filtered = all.stream()
                .filter(c -> (c.getName() != null && c.getName().toLowerCase().contains(query)) || 
                            (c.getEmail() != null && c.getEmail().toLowerCase().contains(query)))
                .collect(Collectors.toList());
        }
        
        int total = filtered.size();
        int fromIndex = Math.min(p * s, total);
        int toIndex = Math.min(fromIndex + s, total);
        
        Map<String,Object> resp = new HashMap<>();
        resp.put("content", filtered.subList(fromIndex, toIndex));
        resp.put("page", p);
        resp.put("size", s);
        resp.put("totalElements", total);
        resp.put("totalPages", (int) Math.ceil((double) total / s));
        return ResponseEntity.ok(resp);
    }
    
    // Get customer by ID
    @GetMapping("/customers/{id}")
    public ResponseEntity<?> getCustomer(HttpServletRequest req, @PathVariable Long id) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        return customerRepository.findById(id)
            .map(customer -> {
                Map<String, Object> customerMap = new HashMap<>();
                customerMap.put("id", customer.getId());
                customerMap.put("name", customer.getName());
                customerMap.put("email", customer.getEmail());
                customerMap.put("role", customer.getRole());
                customerMap.put("createdAt", customer.getCreatedAt());
                return ResponseEntity.ok(customerMap);
            })
            .orElse(ResponseEntity.notFound().build());
    }
    
    // Get customer orders
    @GetMapping("/customers/{id}/orders")
    public ResponseEntity<?> getCustomerOrders(HttpServletRequest req, @PathVariable Long id) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        
        // 检查客户是否存在
        if (!customerRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        List<Order> allOrders = orderRepository.findAll();
        List<Order> customerOrders = allOrders.stream()
            .filter(order -> order.getCustomer() != null && order.getCustomer().getId().equals(id))
            .collect(Collectors.toList());
            
        return ResponseEntity.ok(customerOrders);
    }

    // logs with search and pagination
    @GetMapping("/logs")
    public ResponseEntity<?> listLogs(HttpServletRequest req, String q, Integer page, Integer size) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        int p = page == null || page < 0 ? 0 : page;
        int s = size == null || size <= 0 ? 50 : size;
        List<UserActionLog> all = logRepository.findAll();
        final String term = q == null ? null : q.toLowerCase();
        List<UserActionLog> filtered = new ArrayList<>();
        if (term == null || term.isEmpty()) filtered = all;
        else {
            for (UserActionLog l : all) {
                if ((l.getUser() != null && l.getUser().toLowerCase().contains(term)) || (l.getPath() != null && l.getPath().toLowerCase().contains(term)) || (l.getDetails() != null && l.getDetails().toLowerCase().contains(term))) {
                    filtered.add(l);
                }
            }
        }
        int total = filtered.size();
        int fromIndex = Math.min(p * s, total);
        int toIndex = Math.min(fromIndex + s, total);
        Map<String,Object> resp = new HashMap<>();
        resp.put("content", filtered.subList(fromIndex, toIndex));
        resp.put("page", p);
        resp.put("size", s);
        resp.put("totalElements", total);
        resp.put("totalPages", (int) Math.ceil((double) total / s));
        return ResponseEntity.ok(resp);
    }
    
    // Customer behavior statistics
    @GetMapping("/customer-behavior")
    public ResponseEntity<?> customerBehaviorStats(HttpServletRequest req, String from, String to) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        
        Instant parsedF = null, parsedT = null;
        try { 
            if (from != null) parsedF = Instant.parse(from); 
            if (to != null) parsedT = Instant.parse(to); 
        } catch (DateTimeParseException e) { 
            return ResponseEntity.badRequest().body("Invalid date format. Use ISO-8601."); 
        }
        
        final Instant f = parsedF;
        final Instant t = parsedT;
        
        List<UserActionLog> allLogs = logRepository.findAll();
        
        // Filter by date range
        List<UserActionLog> filteredLogs = allLogs.stream()
            .filter(log -> {
                if (f != null && log.getCreatedAt().isBefore(f)) return false;
                if (t != null && log.getCreatedAt().isAfter(t)) return false;
                return true;
            })
            .collect(Collectors.toList());
        
        // Calculate statistics
        Map<String, Object> stats = new HashMap<>();
        
        // Count total actions
        stats.put("totalActions", filteredLogs.size());
        
        // Count unique users
        Set<String> uniqueUsers = filteredLogs.stream()
            .map(UserActionLog::getUser)
            .filter(user -> user != null)
            .collect(Collectors.toSet());
        stats.put("uniqueUsers", uniqueUsers.size());
        
        // Count by path (browse behavior)
        Map<String, Long> pathCounts = filteredLogs.stream()
            .collect(Collectors.groupingBy(
                UserActionLog::getPath,
                Collectors.counting()
            ));
        stats.put("pathCounts", pathCounts);
        
        // Count by user (activity level)
        Map<String, Long> userActivity = filteredLogs.stream()
            .filter(log -> log.getUser() != null)
            .collect(Collectors.groupingBy(
                UserActionLog::getUser,
                Collectors.counting()
            ));
        stats.put("userActivity", userActivity);
        
        // Identify popular products (from product view logs)
        Map<String, Long> productViews = filteredLogs.stream()
            .filter(log -> log.getPath().startsWith("/api/products") && "GET".equals(log.getMethod()))
            .collect(Collectors.groupingBy(
                log -> extractProductIdFromPath(log.getPath()),
                Collectors.counting()
            ));
        stats.put("productViews", productViews);
        
        return ResponseEntity.ok(stats);
    }
    
    private String extractProductIdFromPath(String path) {
        // Extract product ID from path like /api/products/123
        if (path.startsWith("/api/products/")) {
            String[] parts = path.split("/");
            if (parts.length >= 3) {
                return parts[parts.length - 1];
            }
        }
        return "unknown";
    }

    @GetMapping("/sales")
    public ResponseEntity<?> salesReport(HttpServletRequest req, String from, String to) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        Instant parsedF = null, parsedT = null;
        try { if (from != null) parsedF = Instant.parse(from); if (to != null) parsedT = Instant.parse(to); } catch (DateTimeParseException e) { return ResponseEntity.badRequest().body("Invalid date format. Use ISO-8601."); }
        
        final Instant f = parsedF;
        final Instant t = parsedT;
        List<Order> all = orderRepository.findAll();
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (Order o : all) {
            Instant c = o.getCreatedAt();
            if ((f == null || !c.isBefore(f)) && (t == null || !c.isAfter(t))) {
                for (OrderItem it : o.getItems()) {
                    total = total.add(it.getPrice().multiply(java.math.BigDecimal.valueOf(it.getQuantity())));
                }
                count++;
            }
        }
        Map<String,Object> result = new HashMap<>();
        result.put("orders", count);
        result.put("revenue", total);
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/sales/detailed")
    public ResponseEntity<?> detailedSalesReport(HttpServletRequest req, String from, String to) {
        if (!isAdmin(req)) return ResponseEntity.status(403).body("Forbidden");
        Instant parsedF = null, parsedT = null;
        try { if (from != null) parsedF = Instant.parse(from); if (to != null) parsedT = Instant.parse(to); } catch (DateTimeParseException e) { return ResponseEntity.badRequest().body("Invalid date format. Use ISO-8601."); }
        
        final Instant f = parsedF;
        final Instant t = parsedT;
        
        List<Order> all = orderRepository.findAll();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalOrders = 0;
        int totalItems = 0;
        Map<String, Integer> productSales = new HashMap<>(); // 产品销售数量统计
        Map<String, BigDecimal> productRevenue = new HashMap<>(); // 产品收入统计
        
        for (Order o : all) {
            Instant c = o.getCreatedAt();
            if ((f == null || !c.isBefore(f)) && (t == null || !c.isAfter(t))) {
                for (OrderItem it : o.getItems()) {
                    if (it.getProduct() != null) {
                        String productName = it.getProduct().getName();
                        int quantity = it.getQuantity();
                        BigDecimal price = it.getPrice();
                        BigDecimal itemTotal = price.multiply(java.math.BigDecimal.valueOf(quantity));
                        
                        totalRevenue = totalRevenue.add(itemTotal);
                        totalItems += quantity;
                        
                        // 统计产品销售数量
                        productSales.put(productName, productSales.getOrDefault(productName, 0) + quantity);
                        // 统计产品收入
                        productRevenue.put(productName, productRevenue.getOrDefault(productName, BigDecimal.ZERO).add(itemTotal));
                    }
                }
                totalOrders++;
            }
        }
        
        Map<String,Object> result = new HashMap<>();
        result.put("totalOrders", totalOrders);
        result.put("totalRevenue", totalRevenue);
        result.put("totalItems", totalItems);
        result.put("productSales", productSales);
        result.put("productRevenue", productRevenue);
        
        return ResponseEntity.ok(result);
    }
}