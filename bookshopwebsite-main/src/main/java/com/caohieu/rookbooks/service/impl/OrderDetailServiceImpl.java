package com.caohieu.rookbooks.service.impl;

import com.caohieu.rookbooks.entity.Order;
import com.caohieu.rookbooks.entity.OrderDetail;
import com.caohieu.rookbooks.repository.OrderDetailRepository;
import com.caohieu.rookbooks.service.OrderDetailService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@AllArgsConstructor
@Service
public class OrderDetailServiceImpl implements OrderDetailService {

    private OrderDetailRepository orderDetailRepository;

    @Override
    public List<OrderDetail> getAllOrderDetailByOrder(Order order) {
        return orderDetailRepository.findByOrder(order);
    }
}
