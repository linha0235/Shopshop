package com.itheima.shopshop.controller;
import com.itheima.shopshop.model.BrowsingHistory;
import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Product;
import com.itheima.shopshop.repository.BrowsingHistoryRepository;
import com.itheima.shopshop.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository productRepository;
    private final BrowsingHistoryRepository browsingHistoryRepository;

    public ProductController(ProductRepository productRepository, BrowsingHistoryRepository browsingHistoryRepository) {
        this.productRepository = productRepository;
        this.browsingHistoryRepository = browsingHistoryRepository;
    }

    @GetMapping
    public List<Product> list(@RequestParam(value = "q", required = false) String q,
                              @RequestParam(value = "includeInactive", required = false, defaultValue = "false") boolean includeInactive) {
        List<Product> all = productRepository.findAll();
        // filter active by default
        List<Product> filtered = all.stream().filter(p -> includeInactive || p.isActive()).collect(Collectors.toList());
        if (q == null || q.trim().isEmpty()) return filtered;
        String term = q.toLowerCase();
        return filtered.stream().filter(p -> (p.getName() != null && p.getName().toLowerCase().contains(term)) || (p.getDescription() != null && p.getDescription().toLowerCase().contains(term))).collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> get(@PathVariable Long id, HttpServletRequest req) {
        Optional<Product> p = productRepository.findById(id);
        if (!p.isPresent()) {
            return ResponseEntity.notFound().build();
        }
        
        // 记录用户浏览历史（如果用户已登录）
        Object u = req.getAttribute("currentUser");
        if (u != null && u instanceof Customer) {
            Customer customer = (Customer) u;
            
            // 检查是否已存在浏览记录，如果存在则更新时间
            com.itheima.shopshop.model.BrowsingHistory existing = browsingHistoryRepository.findByCustomerAndProductId(customer, id);
            if (existing != null) {
                existing.setViewedAt(Instant.now());
                browsingHistoryRepository.save(existing);
            } else {
                // 创建新的浏览记录
                com.itheima.shopshop.model.BrowsingHistory history = new com.itheima.shopshop.model.BrowsingHistory();
                history.setCustomer(customer);
                history.setProductId(id);
                history.setProductName(p.get().getName());
                history.setViewedAt(Instant.now());
                browsingHistoryRepository.save(history);
            }
        }
        
        return ResponseEntity.ok(p.get());
    }

    // Admin: create product (for demo, admin check is simple)
    @PostMapping
    public ResponseEntity<?> create(@Validated @RequestBody Product product, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        // check admin
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        Product saved = productRepository.save(product);
        return ResponseEntity.status(201).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Product product, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        return productRepository.findById(id).map(existing -> {
            existing.setName(product.getName());
            existing.setDescription(product.getDescription());
            existing.setPrice(product.getPrice());
            existing.setStock(product.getStock());
            existing.setActive(product.isActive());
            productRepository.save(existing);
            return ResponseEntity.ok(existing);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        productRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // Admin endpoint: update stock
    @PatchMapping("/{id}/stock")
    public ResponseEntity<?> updateStock(@PathVariable Long id, @RequestParam("stock") Integer stock, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        return productRepository.findById(id).map(p -> {
            p.setStock(stock);
            productRepository.save(p);
            return ResponseEntity.ok(p);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Admin endpoint: toggle active
    @PatchMapping("/{id}/active")
    public ResponseEntity<?> setActive(@PathVariable Long id, @RequestParam("active") boolean active, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        return productRepository.findById(id).map(p -> {
            p.setActive(active);
            productRepository.save(p);
            return ResponseEntity.ok(p);
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    private boolean isAdmin(Object user) {
        try {
            Class<?> c = user.getClass();
            Object role = c.getMethod("getRole").invoke(user);
            return role != null && role.toString().equals("ADMIN");
        } catch (Exception e) {
            return false;
        }
    }
}