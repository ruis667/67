package org.example.dao;

import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.dto.PageResult;

import java.util.List;

public interface OrderDao {

    int insert(Order order);

    void insertItems(List<OrderItem> items);

    Order findById(int id);

    List<OrderItem> findItems(int orderId);

    PageResult<Order> page(Integer userId, String status, String keyword, int page, int size);

    /** 条件更新：只有当前状态等于 fromStatus 才会改，返回 0 表示被别人抢先改过（并发安全） */
    int updateStatus(int id, String fromStatus, String toStatus, String rejectReason);
}
