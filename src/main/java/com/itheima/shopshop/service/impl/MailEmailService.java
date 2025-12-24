package com.itheima.shopshop.service.impl;

import com.itheima.shopshop.model.Order;
import com.itheima.shopshop.model.OrderItem;
import com.itheima.shopshop.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;

@Primary
@Service
public class MailEmailService implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${spring.mail.nickname:ShopShop}")
    private String fromName;

    @Autowired
    public MailEmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendOrderConfirmation(String to, Order order) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setFrom(fromEmail);
        message.setSubject("订单确认 - ShopShop");
        message.setText(buildOrderConfirmationContent(order));
        mailSender.send(message);
    }

    private String buildOrderConfirmationContent(Order order) {
        StringBuilder content = new StringBuilder();
        content.append("尊敬的客户，您好！\n\n");
        content.append("您的订单已成功提交，订单详情如下：\n\n");
        content.append("订单号：").append(order.getId()).append("\n");
        content.append("订单状态：").append(order.getStatus() != null ? order.getStatus() : "待处理").append("\n");
        content.append("创建时间：").append(order.getCreatedAt() != null ? order.getCreatedAt().toString() : "未知").append("\n\n");
        
        if (order.getItems() != null && !order.getItems().isEmpty()) {
            content.append("订单明细：\n");
            for (int i = 0; i < order.getItems().size(); i++) {
                OrderItem item = order.getItems().get(i);
                if (item.getProduct() != null) {
                    content.append("  ").append(i + 1).append(". ")
                           .append(item.getProduct().getName())
                           .append(" x ").append(item.getQuantity())
                           .append(" = ¥").append(item.getPrice().multiply(java.math.BigDecimal.valueOf(item.getQuantity())))
                           .append("\n");
                }
            }
        }
        
        content.append("\n感谢您在 ShopShop 购物，我们将尽快为您处理订单！\n\n");
        content.append("此邮件为系统自动发送，请勿回复。");
        
        return content.toString();
    }
}