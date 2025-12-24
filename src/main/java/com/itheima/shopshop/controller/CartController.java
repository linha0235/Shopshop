package com.itheima.shopshop.controller;

import com.itheima.shopshop.dto.OrderRequest;
import com.itheima.shopshop.dto.OrderItemRequest;
import com.itheima.shopshop.model.Order;
import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.service.OrderService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final OrderService orderService;
    private final CustomerRepository customerRepository;
    
    // 使用内存存储用户购物车，实际项目中应该使用数据库或Redis
    private static final Map<Long, Map<Long, Integer>> userCarts = new ConcurrentHashMap<>();

    public CartController(OrderService orderService, CustomerRepository customerRepository) {
        this.orderService = orderService;
        this.customerRepository = customerRepository;
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/add")
    public Map<String,Object> addToCart(@RequestParam Long productId, @RequestParam Integer qty, HttpServletRequest request) {
        Object userAttr = request.getAttribute("currentUser");
        if (!(userAttr instanceof Customer)) {
            // 如果用户未通过JWT认证，使用Session存储（兼容未登录用户）
            HttpSession session = request.getSession(true);
            Map<Long,Integer> cart = (Map<Long,Integer>) session.getAttribute("cart");
            if (cart == null) {
                cart = new HashMap<>();
                session.setAttribute("cart", cart);
            }
            cart.put(productId, cart.getOrDefault(productId,0) + qty);
            
            Map<String,Object> result = new HashMap<>();
            result.put("msg", "added");
            result.put("cart", cart);
            return result;
        }
        
        // 用户已登录，使用用户ID存储购物车
        Customer customer = (Customer) userAttr;
        Long customerId = customer.getId();
        
        Map<Long, Integer> userCart = userCarts.computeIfAbsent(customerId, k -> new HashMap<>());
        userCart.put(productId, userCart.getOrDefault(productId, 0) + qty);
        
        Map<String,Object> result = new HashMap<>();
        result.put("msg", "added");
        result.put("cart", userCart);
        return result;
    }

    @SuppressWarnings("unchecked")
    @GetMapping
    public Map<String,Object> getCart(HttpServletRequest request) {
        Object userAttr = request.getAttribute("currentUser");
        if (!(userAttr instanceof Customer)) {
            // 如果用户未通过JWT认证，使用Session存储（兼容未登录用户）
            HttpSession session = request.getSession(true);
            Map<Long,Integer> cart = (Map<Long,Integer>) session.getAttribute("cart");
            if (cart == null) {
                cart = new HashMap<>();
                session.setAttribute("cart", cart);
            }
            
            Map<String,Object> result = new HashMap<>();
            result.put("cart", cart);
            return result;
        }
        
        // 用户已登录，使用用户ID获取购物车
        Customer customer = (Customer) userAttr;
        Long customerId = customer.getId();
        
        Map<Long, Integer> userCart = userCarts.getOrDefault(customerId, new HashMap<>());
        
        Map<String,Object> result = new HashMap<>();
        result.put("cart", userCart);
        return result;
    }
    
    @SuppressWarnings("unchecked")
    @DeleteMapping("/{productId}")
    public Map<String,Object> removeFromCart(@PathVariable Long productId, HttpServletRequest request) {
        Object userAttr = request.getAttribute("currentUser");
        if (!(userAttr instanceof Customer)) {
            // 如果用户未通过JWT认证，使用Session存储（兼容未登录用户）
            HttpSession session = request.getSession(true);
            Map<Long,Integer> cart = (Map<Long,Integer>) session.getAttribute("cart");
            if (cart == null) {
                cart = new HashMap<>();
                session.setAttribute("cart", cart);
            }
            
            cart.remove(productId);
            
            Map<String,Object> result = new HashMap<>();
            result.put("msg", "removed");
            result.put("cart", cart);
            return result;
        }
        
        // 用户已登录，使用用户ID操作购物车
        Customer customer = (Customer) userAttr;
        Long customerId = customer.getId();
        
        Map<Long, Integer> userCart = userCarts.getOrDefault(customerId, new HashMap<>());
        userCart.remove(productId);
        
        Map<String,Object> result = new HashMap<>();
        result.put("msg", "removed");
        result.put("cart", userCart);
        return result;
    }
    
    @SuppressWarnings("unchecked")
    @PostMapping("/checkout")
    public Map<String,Object> checkout(HttpServletRequest request) {
        Object userAttr = request.getAttribute("currentUser");
        if (!(userAttr instanceof Customer)) {
            Map<String,Object> result = new HashMap<>();
            result.put("error", "not logged in");
            return result;
        }

        Customer customer = (Customer) userAttr;
        Long customerId = customer.getId();

        // 获取用户购物车
        Map<Long, Integer> cart = userCarts.getOrDefault(customerId, new HashMap<>());
        if (cart == null || cart.isEmpty()) {
            Map<String,Object> result = new HashMap<>();
            result.put("error", "cart empty");
            return result;
        }

        // build OrderRequest
        OrderRequest req = new OrderRequest();
        List<OrderItemRequest> items = new ArrayList<>();
        for (Map.Entry<Long,Integer> e : cart.entrySet()) {
            OrderItemRequest it = new OrderItemRequest();
            it.setProductId(e.getKey());
            it.setQuantity(e.getValue());
            items.add(it);
        }
        req.setItems(items);

        try {
            Order saved = orderService.placeOrder(customerId, req);
            // 清空用户购物车
            userCarts.remove(customerId);
            
            Map<String,Object> result = new HashMap<>();
            result.put("msg", "order placed");
            result.put("orderId", saved.getId());
            return result;
        } catch (IllegalArgumentException ex) {
            Map<String,Object> result = new HashMap<>();
            result.put("error", ex.getMessage());
            return result;
        } catch (Exception ex) {
            Map<String,Object> result = new HashMap<>();
            result.put("error", "internal error");
            return result;
        }
    }
}