package com.caohieu.rookbooks.service;

import com.caohieu.rookbooks.entity.Order;
import com.caohieu.rookbooks.entity.OrderDetail;

import java.util.List;

public interface OrderDetailService {
    List<OrderDetail> getAllOrderDetailByOrder(Order order);
}
