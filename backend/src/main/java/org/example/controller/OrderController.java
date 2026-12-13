package org.example.controller;

import org.example.domain.Order;
import jakarta.validation.Valid;
import org.example.dto.OrderCreateRequest;
import org.example.dto.PageResult;
import org.example.security.CurrentUser;
import org.example.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 订单：学生下单/查自己的/取消；食堂接单/完成/驳回；管理员两者都能做。
 * 具体能不能做由 @PreAuthorize 上的「权限」决定（RBAC），
 * 而「这条订单是不是你的」由 Service 里的归属校验兜底（越权 403）。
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
    public Order create(@Valid @RequestBody OrderCreateRequest request) {
        return orderService.create(currentUser.id(), request);
    }

    /** 我的订单（分页 + 状态筛选 + 关键字搜索） */
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('order:read:self')")
    public PageResult<Order> myOrders(@RequestParam(required = false) String status,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "5") int size) {
        return orderService.pageMine(currentUser.id(), status, keyword, page, size);
    }

    /** 全部订单（食堂 / 管理员） */
    @GetMapping
    @PreAuthorize("hasAuthority('order:read:all')")
    public PageResult<Order> allOrders(@RequestParam(required = false) String status,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "5") int size) {
        return orderService.pageAll(status, keyword, page, size);
    }

    /** 订单详情：本人或食堂/管理员才能看，别人看 → 403 */
    @GetMapping("/{id}")
    public Order detail(@PathVariable int id) {
        return orderService.get(id, currentUser.id(), currentUser.has("order:read:all"));
    }

    /** 食堂接单 */
    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('order:accept')")
    public Order accept(@PathVariable int id) {
        return orderService.accept(id);
    }

    /** 出餐完成 */
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('order:complete')")
    public Order complete(@PathVariable int id) {
        return orderService.complete(id);
    }

    /** 驳回（必须带原因） */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('order:reject')")
    public Order reject(@PathVariable int id, @RequestBody(required = false) Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        return orderService.reject(id, reason);
    }

    /** 学生取消自己的待接单订单 */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('order:cancel')")
    public Order cancel(@PathVariable int id) {
        return orderService.cancel(id, currentUser.id());
    }
}
