package com.itheima.shopshop.service.impl;

import com.itheima.shopshop.model.Order;
import com.itheima.shopshop.service.EmailService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
public class ConsoleEmailService implements EmailService {
    @Override
    public void sendOrderConfirmation(String to, Order order) {
        System.out.println("[EMAIL] To=" + to + " OrderId=" + order.getId() + " Status=" + order.getStatus());
    }
}