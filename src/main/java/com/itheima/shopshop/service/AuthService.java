package com.itheima.shopshop.service;

import com.itheima.shopshop.dto.AuthRequest;
import com.itheima.shopshop.dto.AuthResponse;
import com.itheima.shopshop.model.Customer;

public interface AuthService {
    Customer register(Customer user);
    AuthResponse login(AuthRequest request);
}

