package com.itheima.shopshop.controller;

import com.itheima.shopshop.model.BrowsingHistory;
import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Product;
import com.itheima.shopshop.repository.BrowsingHistoryRepository;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/history")
public class BrowsingHistoryController {

    private final BrowsingHistoryRepository browsingHistoryRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    public BrowsingHistoryController(BrowsingHistoryRepository browsingHistoryRepository,
                                    CustomerRepository customerRepository,
                                    ProductRepository productRepository) {
        this.browsingHistoryRepository = browsingHistoryRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
    }

    // 记录用户浏览商品
    @PostMapping("/view-product")
    public ResponseEntity<?> recordView(HttpServletRequest req, @RequestParam Long productId) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        Customer customer = (Customer) u;

        // 获取商品信息
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) return ResponseEntity.badRequest().build();

        // 检查是否已存在浏览记录，如果存在则更新时间
        BrowsingHistory existing = browsingHistoryRepository.findByCustomerAndProductId(customer, productId);
        if (existing != null) {
            existing.setViewedAt(Instant.now());
            browsingHistoryRepository.save(existing);
        } else {
            // 创建新的浏览记录
            BrowsingHistory history = new BrowsingHistory();
            history.setCustomer(customer);
            history.setProductId(productId);
            history.setProductName(product.getName());
            history.setViewedAt(Instant.now());
            browsingHistoryRepository.save(history);
        }

        return ResponseEntity.ok().build();
    }

    // 获取用户浏览历史
    @GetMapping("/browsing")
    public ResponseEntity<?> getBrowsingHistory(HttpServletRequest req) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        Customer customer = (Customer) u;

        List<BrowsingHistory> historyList = browsingHistoryRepository.findByCustomerOrderByViewedAtDesc(customer);

        // 转换为简单对象返回，避免循环引用
        List<Object> result = historyList.stream().map(h -> {
            return new Object() {
                public Long id = h.getId();
                public Long productId = h.getProductId();
                public String productName = h.getProductName();
                public String viewedAt = h.getViewedAt().toString();
            };
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    // 清除用户浏览历史
    @DeleteMapping("/browsing")
    public ResponseEntity<?> clearBrowsingHistory(HttpServletRequest req) {
        Object u = req.getAttribute("currentUser");
        if (u == null) return ResponseEntity.status(401).body("Unauthorized");
        Customer customer = (Customer) u;

        List<BrowsingHistory> historyList = browsingHistoryRepository.findByCustomerOrderByViewedAtDesc(customer);
        browsingHistoryRepository.deleteAll(historyList);

        return ResponseEntity.ok().build();
    }
}