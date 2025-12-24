package com.itheima.shopshop.config;

import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Product;
import com.itheima.shopshop.model.Role;
import com.itheima.shopshop.repository.CustomerRepository;
import com.itheima.shopshop.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public DataInitializer(CustomerRepository customerRepository, ProductRepository productRepository) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Override
    public void run(String... args) throws Exception {
        if (customerRepository.count() == 0) {
            Customer admin = new Customer();
            admin.setName("Admin");
            admin.setEmail("admin@example.com");
            admin.setPassword(passwordEncoder.encode("admin")); // 使用BCrypt加密密码
            admin.setRole(Role.ADMIN);
            customerRepository.save(admin);

            Customer user = new Customer();
            user.setName("User");
            user.setEmail("user@example.com");
            user.setPassword(passwordEncoder.encode("user")); // 使用BCrypt加密密码
            user.setRole(Role.CUSTOMER);
            customerRepository.save(user);
        }

        if (productRepository.count() == 0) {
            Product p = new Product();
            p.setName("Sample Product");
            p.setDescription("Demo product");
            p.setPrice(new java.math.BigDecimal("9.99"));
            p.setStock(100);
            productRepository.save(p);
        }
    }
}