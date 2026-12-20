package org.example.service;

import org.example.dao.DishDao;
import org.example.dao.OrderDao;
import org.example.dao.OrderMessageDao;
import org.example.dao.UserDao;
import org.example.domain.Dish;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.OrderMessage;
import org.example.domain.OrderStatus;
import org.example.domain.User;
import org.example.dto.OrderCreateRequest;
import org.example.dto.PageResult;
import org.example.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 订单核心业务：下单 → 接单 / 驳回 → 外卖员接单配送 → 确认送达，以及顾客取消。
 * 状态流转一律走 {@link OrderStatus#canTransition(String, String)}，
 * 非法跳转（例如把已完成的单再驳回）返回 409。
 */
@Service
public class OrderService {

    @Autowired
    private OrderDao orderDao;

    @Autowired
    private DishDao dishDao;

    @Autowired
    private OrderMessageDao messageDao;

    @Autowired
    private UserDao userDao;

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 下单：价格一律以数据库为准，绝不信任前端传来的金额 */
    @Transactional
    public Order create(int userId, OrderCreateRequest req) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw ApiException.badRequest("请至少选择一道菜");
        }
        if (req.getItems().size() > 20) {
            throw ApiException.badRequest("一单最多 20 种菜品");
        }
        if (req.getRemark() != null && req.getRemark().length() > 200) {
            throw ApiException.badRequest("备注不能超过 200 个字符");
        }

        // 同一个菜点了多次就合并数量
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        for (OrderCreateRequest.Item item : req.getItems()) {
            if (item == null || item.getDishId() == null) {
                throw ApiException.badRequest("菜品 ID 不能为空");
            }
            if (item.getQuantity() <= 0 || item.getQuantity() > 99) {
                throw ApiException.badRequest("菜品数量必须在 1~99 之间");
            }
            quantities.merge(item.getDishId(), item.getQuantity(), Integer::sum);
        }

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Integer, Integer> e : quantities.entrySet()) {
            Dish dish = dishDao.findById(e.getKey());
            if (dish == null) {
                throw ApiException.badRequest("菜品不存在：id=" + e.getKey());
            }
            if (!dish.isOnSale()) {
                throw ApiException.badRequest("菜品已下架或已售罄：" + dish.getName());
            }
            int quantity = e.getValue();
            if (quantity > 99) {
                throw ApiException.badRequest("单个菜品数量不能超过 99 份");
            }
            // 扣库存：一条 SQL 完成「够才扣」，两个人同时抢最后一份时不会超卖；不限量的菜跳过
            if (!dish.isUnlimitedStock() && dishDao.deductStock(dish.getId(), quantity) == 0) {
                throw ApiException.conflict("菜品库存不足：" + dish.getName() + "，请减少数量或换一道菜");
            }
            OrderItem item = new OrderItem(dish.getId(), dish.getName(), dish.getPrice(), quantity);
            items.add(item);
            total = total.add(item.getSubtotal());
        }

        Order order = new Order();
        // 订单号 = SO + 秒级时间戳 + 8 位随机串：同一秒下多单也不会撞唯一索引
        order.setOrderNo("SO" + LocalDateTime.now().format(NO_FMT) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(total);
        order.setRemark(req.getRemark());
        order.setAddress(req.getAddress().trim());
        orderDao.insert(order);

        for (OrderItem item : items) {
            item.setOrderId(order.getId());
        }
        orderDao.insertItems(items);
        order.setItems(items);
        return order;
    }

    public PageResult<Order> pageMine(int userId, String status, String keyword, int page, int size) {
        checkQuery(status, page, size);
        return orderDao.page(userId, status, keyword, Math.max(1, page), Math.min(Math.max(1, size), 50));
    }

    public PageResult<Order> pageAll(String status, String keyword, int page, int size) {
        checkQuery(status, page, size);
        return orderDao.page(null, status, keyword, Math.max(1, page), Math.min(Math.max(1, size), 50));
    }

    private void checkQuery(String status, int page, int size) {
        if (status != null && !status.isBlank() && !OrderStatus.exists(status.trim())) {
            throw ApiException.badRequest("订单状态不合法：" + status);
        }
    }

    /**
     * 查单条：顾客只能看自己的，商家/管理员可以看所有，接了这单的外卖员也能看（越权返回 403）。
     */
    public Order get(int orderId, int currentUserId, boolean staff) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (!staff && !isParticipant(order, currentUserId)) {
            throw ApiException.forbidden("无权查看别人的订单");
        }
        return order;
    }

    /** 这笔订单和当前用户有没有关系：下单的顾客，或接了单的外卖员 */
    private boolean isParticipant(Order order, int userId) {
        return order.getUserId() == userId
                || (order.getRiderId() != null && order.getRiderId() == userId);
    }

    // ===================== 管理员删除订单 =====================

    /** 已经走到终点的订单：已完成、已驳回、已取消。只有这些才允许管理员删除。 */
    public static final Set<String> FINISHED = Set.of(OrderStatus.COMPLETED, OrderStatus.REJECTED, OrderStatus.CANCELLED);

    /**
     * 管理员删除订单。只能删除已结束的订单：
     * 进行中的订单（待接单 / 备餐配送中）如果直接删掉，顾客和外卖员那边的流程会被凭空中断，
     * 所以返回 409，要求先走完流程（完成 / 驳回 / 取消）。
     * 订单明细、留言和已读记录由数据库外键级联一起删除。
     */
    @Transactional
    public void deleteFinished(int orderId) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (!FINISHED.contains(order.getStatus())) {
            throw ApiException.conflict("订单还在进行中，不能删除；请先完成、驳回或取消该订单");
        }
        orderDao.delete(orderId);
    }

    // ===================== 外卖员配送 =====================

    /** 外卖员工作台：可接的配送订单 + 我手上的配送订单 */
    public Map<String, List<Order>> deliverable(int riderId) {
        List<Order> available = new ArrayList<>();
        List<Order> mine = new ArrayList<>();
        for (Order o : orderDao.findAccepted()) {
            if (o.getRiderId() == null) {
                available.add(o);
            } else if (o.getRiderId() == riderId) {
                mine.add(o);
            }
        }
        Map<String, List<Order>> result = new LinkedHashMap<>();
        result.put("available", available);
        result.put("mine", mine);
        return result;
    }

    /**
     * 外卖员抢单：只有商家已接单、且还没有人接的订单才能接。
     * 用一条带条件的 UPDATE 防止两个外卖员同时接到同一单。
     */
    @Transactional
    public Order grab(int orderId, int riderId) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (!OrderStatus.ACCEPTED.equals(order.getStatus())) {
            throw ApiException.conflict("商家还没有接单，暂时不能配送，当前状态：" + order.getStatus());
        }
        if (orderDao.assignRider(orderId, riderId) == 0) {
            throw ApiException.conflict("手慢了，这单已被其他外卖员接走");
        }
        // 在订单留言里留一条通知，顾客和商家不用问就知道是谁在送
        postSystemNotice(orderId, riderId, "外卖员已接单，正在前往商家取餐");
        return orderDao.findById(orderId);
    }

    /** 外卖员确认送达：只能确认自己接的、仍在配送中的订单 */
    public Order deliver(int orderId, int riderId) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (order.getRiderId() == null || order.getRiderId() != riderId) {
            throw ApiException.forbidden("这不是你接的配送单");
        }
        if (orderDao.deliverByRider(orderId, riderId) == 0) {
            throw ApiException.conflict("订单当前状态为 " + order.getStatus() + "，不能确认送达");
        }
        postSystemNotice(orderId, riderId, "外卖员已确认送达，感谢使用");
        return orderDao.findById(orderId);
    }

    private void postSystemNotice(int orderId, int actorId, String text) {
        User actor = userDao.findById(actorId);
        OrderMessage notice = new OrderMessage();
        notice.setOrderId(orderId);
        notice.setSenderId(actorId);          // 记在实际操作的人名下：操作者自己不会看到「未读」
        notice.setSenderName(actor == null ? "系统通知" : displayName(actor));
        notice.setSenderRole("SYSTEM");
        notice.setContent(text);
        messageDao.insert(notice);
    }

    private String displayName(User user) {
        return user.getNickname() == null || user.getNickname().isBlank() ? user.getUsername() : user.getNickname().trim();
    }

    public Order accept(int orderId) {
        return transition(orderId, OrderStatus.PENDING, OrderStatus.ACCEPTED, null);
    }

    public Order complete(int orderId) {
        return transition(orderId, OrderStatus.ACCEPTED, OrderStatus.COMPLETED, null);
    }

    /** 商家驳回待接单订单（必须填原因）；驳回后库存回补 */
    @Transactional
    public Order reject(int orderId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw ApiException.badRequest("驳回必须填写原因");
        }
        if (reason.length() > 200) {
            throw ApiException.badRequest("驳回原因不能超过 200 个字符");
        }
        return transition(orderId, OrderStatus.PENDING, OrderStatus.REJECTED, reason.trim());
    }

    /** 顾客取消自己的待接单订单；取消后库存回补 */
    @Transactional
    public Order cancel(int orderId, int userId) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (order.getUserId() != userId) {
            throw ApiException.forbidden("无权取消别人的订单");
        }
        if (!OrderStatus.PENDING.equals(order.getStatus())) {
            throw ApiException.conflict("只有「待接单」的订单可以取消，当前状态：" + order.getStatus());
        }
        int rows = orderDao.updateStatus(orderId, OrderStatus.PENDING, OrderStatus.CANCELLED, null);
        if (rows == 0) {
            throw ApiException.conflict("订单状态已被其他操作改变，请刷新后重试");
        }
        restoreStock(order);
        return orderDao.findById(orderId);
    }

    /**
     * 订单被取消 / 驳回时，把占用的库存还回去（不限量的菜品不动）。
     * 整个方法在 @Transactional 里，还库存失败会连同状态变更一起回滚。
     */
    private void restoreStock(Order order) {
        if (order == null || order.getItems() == null) {
            return;
        }
        for (OrderItem item : order.getItems()) {
            if (item != null && item.getDishId() != null) {
                dishDao.restoreStock(item.getDishId(), item.getQuantity());
            }
        }
    }

    /** 状态机流转的统一出口 */
    private Order transition(int orderId, String from, String to, String reason) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (!OrderStatus.canTransition(order.getStatus(), to)) {
            throw ApiException.conflict("订单当前状态为 " + order.getStatus() + "，不能执行该操作");
        }
        int rows = orderDao.updateStatus(orderId, from, to, reason);
        if (rows == 0) {
            throw ApiException.conflict("订单状态已被其他操作改变，请刷新后重试");
        }
        if (OrderStatus.REJECTED.equals(to)) {
            restoreStock(order);       // 驳回 = 这单不做了，库存还回去
        }
        return orderDao.findById(orderId);
    }
}
