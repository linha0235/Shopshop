package com.itheima.shopshop.service;

import com.itheima.shopshop.dto.OrderRequest;
import com.itheima.shopshop.model.Order;

public interface OrderService {
    Order placeOrder(Long customerId, OrderRequest request);
}

