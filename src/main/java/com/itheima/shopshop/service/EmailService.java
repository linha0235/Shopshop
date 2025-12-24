package com.itheima.shopshop.service;

import com.itheima.shopshop.model.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

public interface EmailService {
    /**
     * 发送订单确认邮件
     */
    void sendOrderConfirmation(String to, Order order);
}
