package com.itheima.shopshop.controller;

import com.itheima.shopshop.model.Product;
import com.itheima.shopshop.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {
    private final ProductRepository productRepository;

    public AdminProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Create product (admin only)
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Product product, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        Product saved = productRepository.save(product);
        return ResponseEntity.status(201).body(saved);
    }

    // Update product (admin only)
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Product product, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        Optional<Product> maybe = productRepository.findById(id);
        if (!maybe.isPresent()) return ResponseEntity.notFound().build();
        Product existing = maybe.get();
        existing.setName(product.getName());
        existing.setDescription(product.getDescription());
        existing.setPrice(product.getPrice());
        existing.setStock(product.getStock());
        existing.setActive(product.isActive());
        productRepository.save(existing);
        return ResponseEntity.ok(existing);
    }

    // Delete product (admin only)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest req) {
        Object user = req.getAttribute("currentUser");
        if (user == null) return ResponseEntity.status(401).body("Unauthorized");
        if (!isAdmin(user)) return ResponseEntity.status(403).body("Forbidden");
        if (!productRepository.existsById(id)) return ResponseEntity.notFound().build();
        productRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // List products (include inactive if requested via query in frontend)
    @GetMapping
    public List<Product> list() {
        return productRepository.findAll();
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