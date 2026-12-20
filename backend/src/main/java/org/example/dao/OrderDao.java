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

    /** 外卖员工作台：商家已接单（备餐中）的全部订单，先下单的排前面 */
    List<Order> findAccepted();

    /**
     * 外卖员抢单：只有「备餐中且还没有人接」的订单才会写入 riderId。
     * 两个外卖员同时点接单时，数据库保证只有一个成功（返回 1），另一个返回 0。
     */
    int assignRider(int id, int riderId);

    /** 外卖员确认送达：只有「这单是我的、且仍是备餐中」才会变成已完成 */
    int deliverByRider(int id, int riderId);

    /**
     * 删除订单（管理员）。订单明细、留言和已读记录由数据库外键级联一起删除。
     * 返回删除的行数：0 表示订单不存在或刚被别人删掉。
     */
    int delete(int id);
}
