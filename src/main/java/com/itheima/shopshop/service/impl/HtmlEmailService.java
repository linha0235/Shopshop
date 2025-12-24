package com.itheima.shopshop.service.impl;

import com.itheima.shopshop.model.Order;
import com.itheima.shopshop.model.OrderItem;
import com.itheima.shopshop.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.text.DecimalFormat;

@Service
public class HtmlEmailService implements EmailService {

    private final JavaMailSender mailSender;

    @Autowired
    public HtmlEmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendOrderConfirmation(String to, Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setTo(to);
            helper.setSubject("订单确认 - ShopShop");
            helper.setText(buildHtmlOrderConfirmationContent(order), true);
            
            mailSender.send(message);
        } catch (MessagingException e) {
            // 如果HTML邮件发送失败，回退到普通文本邮件
            System.err.println("HTML邮件发送失败，尝试发送文本邮件: " + e.getMessage());
            fallbackToTextEmail(to, order);
        }
    }

    private void fallbackToTextEmail(String to, Order order) {
        try {
            org.springframework.mail.SimpleMailMessage message = new org.springframework.mail.SimpleMailMessage();
            message.setTo(to);
            message.setSubject("订单确认 - ShopShop");
            message.setText(buildOrderConfirmationContent(order));
            mailSender.send(message);
        } catch (Exception e2) {
            System.err.println("文本邮件发送也失败: " + e2.getMessage());
        }
    }

    private String buildHtmlOrderConfirmationContent(Order order) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>")
            .append("<html><head><meta charset='UTF-8'><title>订单确认</title></head><body>")
            .append("<div style='font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; padding: 20px; background-color: #f9f9f9;'>")
            .append("<div style='background-color: white; padding: 30px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1);'>")
            .append("<div style='text-align: center; border-bottom: 2px solid #2b6cb0; padding-bottom: 20px; margin-bottom: 20px;'>")
            .append("<h1 style='color: #2b6cb0; margin: 0;'>ShopShop</h1>")
            .append("<p style='color: #6b7280; margin: 5px 0 0 0;'>您的在线购物平台</p>")
            .append("</div>")
            .append("<h2 style='color: #1f2937;'>订单确认</h2>")
            .append("<p style='color: #4b5563; line-height: 1.6;'>尊敬的客户，您好！</p>")
            .append("<p style='color: #4b5563; line-height: 1.6;'>您的订单已成功提交，订单详情如下：</p>")
            
            .append("<div style='background-color: #f8fafc; padding: 15px; border-radius: 6px; margin: 20px 0;'>")
            .append("<h3 style='margin-top: 0; color: #1f2937;'>订单信息</h3>")
            .append("<table style='width: 100%; border-collapse: collapse;'>")
            .append("<tr><td style='padding: 8px; border-bottom: 1px solid #e5e7eb;'><strong>订单号</strong></td><td style='padding: 8px; border-bottom: 1px solid #e5e7eb;'>").append(order.getId()).append("</td></tr>")
            .append("<tr><td style='padding: 8px; border-bottom: 1px solid #e5e7eb;'><strong>订单状态</strong></td><td style='padding: 8px; border-bottom: 1px solid #e5e7eb;'>").append(order.getStatus() != null ? order.getStatus() : "待处理").append("</td></tr>")
            .append("<tr><td style='padding: 8px; border-bottom: 1px solid #e5e7eb;'><strong>创建时间</strong></td><td style='padding: 8px; border-bottom: 1px solid #e5e7eb;'>").append(order.getCreatedAt() != null ? order.getCreatedAt().toString() : "未知").append("</td></tr>")
            .append("</table>")
            .append("</div>");

        if (order.getItems() != null && !order.getItems().isEmpty()) {
            html.append("<h3 style='color: #1f2937;'>订单明细</h3>")
                .append("<table style='width: 100%; border-collapse: collapse; margin: 15px 0;'>")
                .append("<thead><tr style='background-color: #edf2f7;'>")
                .append("<th style='padding: 10px; text-align: left;'>商品</th>")
                .append("<th style='padding: 10px; text-align: center;'>单价</th>")
                .append("<th style='padding: 10px; text-align: center;'>数量</th>")
                .append("<th style='padding: 10px; text-align: right;'>小计</th>")
                .append("</tr></thead>")
                .append("<tbody>");

            BigDecimal total = BigDecimal.ZERO;
            for (OrderItem item : order.getItems()) {
                if (item.getProduct() != null) {
                    BigDecimal subtotal = item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                    total = total.add(subtotal);
                    
                    html.append("<tr style='border-bottom: 1px solid #e5e7eb;'>")
                        .append("<td style='padding: 10px;'>").append(escapeHtml(item.getProduct().getName())).append("</td>")
                        .append("<td style='padding: 10px; text-align: center;'>¥").append(item.getPrice()).append("</td>")
                        .append("<td style='padding: 10px; text-align: center;'>").append(item.getQuantity()).append("</td>")
                        .append("<td style='padding: 10px; text-align: right;'>¥").append(subtotal).append("</td>")
                        .append("</tr>");
                }
            }

            html.append("</tbody>")
                .append("<tfoot>")
                .append("<tr style='background-color: #f8fafc; font-weight: bold;'>")
                .append("<td colspan='3' style='padding: 10px; text-align: right;'>总计</td>")
                .append("<td style='padding: 10px; text-align: right;'>¥").append(total).append("</td>")
                .append("</tr>")
                .append("</tfoot>")
                .append("</table>");
        }

        html.append("<div style='margin-top: 30px; padding: 15px; background-color: #eff6ff; border-left: 4px solid #3b82f6; border-radius: 4px;'>")
            .append("<p style='margin: 0; color: #1e40af;'>感谢您在 ShopShop 购物，我们将尽快为您处理订单！</p>")
            .append("</div>")
            
            .append("<div style='margin-top: 20px; padding-top: 15px; border-top: 1px solid #e5e7eb; color: #9ca3af; font-size: 0.9em; text-align: center;'>")
            .append("<p>此邮件为系统自动发送，请勿回复。</p>")
            .append("<p>如有疑问，请联系客服</p>")
            .append("</div>")
            .append("</div>")
            .append("</div>")
            .append("</body></html>");

        return html.toString();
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
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < order.getItems().size(); i++) {
                OrderItem item = order.getItems().get(i);
                if (item.getProduct() != null) {
                    BigDecimal subtotal = item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                    total = total.add(subtotal);
                    content.append("  ").append(i + 1).append(". ")
                           .append(item.getProduct().getName())
                           .append(" x ").append(item.getQuantity())
                           .append(" = ¥").append(subtotal)
                           .append("\n");
                }
            }
            content.append("\n总计：¥").append(total);
        }
        
        content.append("\n\n感谢您在 ShopShop 购物，我们将尽快为您处理订单！\n\n");
        content.append("此邮件为系统自动发送，请勿回复。");
        
        return content.toString();
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#x27;");
    }
}