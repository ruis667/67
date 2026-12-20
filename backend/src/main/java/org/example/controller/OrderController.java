package org.example.controller;

import org.example.domain.Order;
import jakarta.validation.Valid;
import org.example.dto.OrderCreateRequest;
import org.example.dto.PageResult;
import org.example.security.CurrentUser;
import org.example.service.OrderService;
import org.example.vo.OrderVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单：顾客下单/查自己的/取消；商家接单/驳回；外卖员接配送单/确认送达；管理员可查看全部并删除已结束的订单。
 * 具体能不能做由 @PreAuthorize 上的「权限」决定（RBAC），
 * 而「这条订单是不是你的」由 Service 里的归属校验兜底（越权 403）。
 * 所有接口返回 {@link OrderVO}（响应对象），不直接返回实体。
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CurrentUser currentUser;

    /** 下单 */
    @PostMapping
    @PreAuthorize("hasAuthority('order:create')")
    public OrderVO create(@Valid @RequestBody OrderCreateRequest request) {
        return OrderVO.from(orderService.create(currentUser.id(), request));
    }

    /** 我的订单（分页 + 状态筛选 + 关键字搜索） */
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('order:read:self')")
    public PageResult<OrderVO> myOrders(@RequestParam(required = false) String status,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "5") int size) {
        return orderService.pageMine(currentUser.id(), status, keyword, page, size).map(OrderVO::from);
    }

    /** 全部订单（商家 / 管理员） */
    @GetMapping
    @PreAuthorize("hasAuthority('order:read:all')")
    public PageResult<OrderVO> allOrders(@RequestParam(required = false) String status,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "5") int size) {
        return orderService.pageAll(status, keyword, page, size).map(OrderVO::from);
    }

    /**
     * 订单详情。两层校验：
     *   1. 方法级权限：必须拥有任一「查看订单」权限（顾客看自己的 / 商家管理员看全部 / 外卖员看配送中的）；
     *   2. 归属校验（Service）：不是自己的订单 → 403。
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('order:read:self','order:read:all','order:read:deliver')")
    public OrderVO detail(@PathVariable int id) {
        return OrderVO.from(orderService.get(id, currentUser.id(), currentUser.has("order:read:all")));
    }

    /** 商家接单 */
    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('order:accept')")
    public OrderVO accept(@PathVariable int id) {
        return OrderVO.from(orderService.accept(id));
    }

    /** 确认送达 */
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('order:complete')")
    public OrderVO complete(@PathVariable int id) {
        return OrderVO.from(orderService.complete(id));
    }

    /** 驳回（必须带原因） */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('order:reject')")
    public OrderVO reject(@PathVariable int id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return OrderVO.from(orderService.reject(id, reason));
    }

    /** 顾客取消自己的待接单订单 */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('order:cancel')")
    public OrderVO cancel(@PathVariable int id) {
        return OrderVO.from(orderService.cancel(id, currentUser.id()));
    }

    // ===================== 外卖员配送 =====================

    /** 外卖员工作台：{ available: 可接的配送订单, mine: 我接的配送订单 } */
    @GetMapping("/deliverable")
    @PreAuthorize("hasAuthority('order:read:deliver')")
    public Map<String, List<OrderVO>> deliverable() {
        Map<String, List<Order>> raw = orderService.deliverable(currentUser.id());
        return Map.of(
                "available", raw.get("available").stream().map(OrderVO::from).toList(),
                "mine", raw.get("mine").stream().map(OrderVO::from).toList());
    }

    /** 外卖员接配送单 */
    @PostMapping("/{id}/grab")
    @PreAuthorize("hasAuthority('order:grab')")
    public OrderVO grab(@PathVariable int id) {
        return OrderVO.from(orderService.grab(id, currentUser.id()));
    }

    /** 外卖员确认送达 */
    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAuthority('order:deliver')")
    public OrderVO deliver(@PathVariable int id) {
        return OrderVO.from(orderService.deliver(id, currentUser.id()));
    }

    // ===================== 管理员删除 =====================

    /**
     * 删除订单（仅管理员）。只能删除已结束的订单（已完成 / 已驳回 / 已取消）；
     * 进行中的订单返回 409，订单不存在返回 404。
     * 至此订单具备完整的增（下单）、查（列表 / 详情）、改（状态流转、取消）、删（管理员删除）。
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('order:delete')")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable int id) {
        orderService.deleteFinished(id);
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "删除成功");
        return ResponseEntity.ok(body);
    }
}
