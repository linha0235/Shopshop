package com.itheima.shopshop.dto;

import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.OrderItem;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

public class OrderDTO {
    private Long id;
    private String status;
    private Instant createdAt;
    private List<OrderItemDTO> items;
    private Long customerId;
    private String customerName;
    private String customerEmail;

    public OrderDTO() {}

    public OrderDTO(Long id, String status, Instant createdAt, List<OrderItemDTO> items, Long customerId, String customerName, String customerEmail) {
        this.id = id;
        this.status = status;
        this.createdAt = createdAt;
        this.items = items;
        this.customerId = customerId;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
    }

    // 从Order实体创建DTO的构造函数
    public OrderDTO(com.itheima.shopshop.model.Order order) {
        this.id = order.getId();
        this.status = order.getStatus();
        this.createdAt = order.getCreatedAt();
        this.customerId = order.getCustomer().getId();
        this.customerName = order.getCustomer().getName();
        this.customerEmail = order.getCustomer().getEmail();

        if (order.getItems() != null) {
            this.items = order.getItems().stream()
                .map(OrderItemDTO::new)
                .collect(Collectors.toList());
        }
    }

    // getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public List<OrderItemDTO> getItems() { return items; }
    public void setItems(List<OrderItemDTO> items) { this.items = items; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
}