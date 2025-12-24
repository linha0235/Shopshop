package com.itheima.shopshop.service.impl;

import com.itheima.shopshop.dto.AuthRequest;
import com.itheima.shopshop.dto.AuthResponse;
import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Role;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.service.AuthService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtAuthService implements AuthService {

    private final CustomerRepository customerRepository;
    private final SecretKey secretKey;
    private final long expirationMs;
    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder passwordEncoder;

    public JwtAuthService(CustomerRepository customerRepository,
                          @Value("${app.jwt.secret}") String secret,
                          @Value("${app.jwt.expirationMs}") long expirationMs) {
        this.customerRepository = customerRepository;
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
        this.passwordEncoder = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    }

    @Override
    public Customer register(Customer user) {
        // 检查邮箱是否已存在
        Optional<Customer> exist = customerRepository.findByEmail(user.getEmail());
        if (exist.isPresent()) {
            throw new IllegalArgumentException("Email already registered");
        }
        
        // 使用BCrypt加密密码
        String encodedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encodedPassword);
        
        // 设置默认角色
        user.setRole(Role.CUSTOMER);
        user.setCreatedAt(Instant.now());
        
        return customerRepository.save(user);
    }

    @Override
    public AuthResponse login(AuthRequest request) {
        Customer user = customerRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        
        // 首先尝试使用BCrypt验证（适用于新注册的用户和已加密的密码）
        if (passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return generateAuthResponse(user);
        }
        
        // 如果BCrypt验证失败，尝试直接比较（兼容旧的明文密码）
        if (request.getPassword().equals(user.getPassword())) {
            // 更新旧密码为BCrypt加密格式
            String encodedPassword = passwordEncoder.encode(user.getPassword());
            user.setPassword(encodedPassword);
            customerRepository.save(user); // 保存更新后的密码
            
            return generateAuthResponse(user);
        }
        
        throw new IllegalArgumentException("Invalid credentials");
    }
    
    private AuthResponse generateAuthResponse(Customer user) {
        long now = System.currentTimeMillis();
        Date exp = new Date(now + expirationMs);

        String jws = Jwts.builder()
                .setSubject(String.valueOf(user.getId()))
                .claim("role", user.getRole().name()) // 添加角色声明
                .setExpiration(exp)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();

        return new AuthResponse(jws, user.getId());
    }
}