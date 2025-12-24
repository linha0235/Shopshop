package com.itheima.shopshop.controller;

import com.itheima.shopshop.dto.AuthRequest;
import com.itheima.shopshop.dto.AuthResponse;
import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final CustomerRepository customerRepository;

    public AuthController(AuthService authService, CustomerRepository customerRepository) {
        this.authService = authService;
        this.customerRepository = customerRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Validated @RequestBody Customer customer, HttpServletRequest req) {
        Customer saved = authService.register(customer);
        // set session user (store email prefix so CartController's session-based checkout can build an email)
        try {
            String email = saved.getEmail() == null ? "" : saved.getEmail();
            String prefix = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
            req.getSession().setAttribute("user", prefix);
        } catch (Exception ignored) {}
        return ResponseEntity.status(HttpStatus.CREATED).body(saved.getId());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request, HttpServletRequest req) {
        AuthResponse resp = authService.login(request);
        // also set session user so session-cart checkout works
        try {
            Optional<Customer> maybe = customerRepository.findById(resp.getUserId());
            if (maybe.isPresent()) {
                String email = maybe.get().getEmail() == null ? "" : maybe.get().getEmail();
                String prefix = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
                req.getSession().setAttribute("user", prefix);
            }
        } catch (Exception ignored) {}
        return ResponseEntity.ok(resp);
    }
}
