package org.example.controller;

import org.example.domain.OrderMessage;
import org.example.security.CurrentUser;
import org.example.service.OrderMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 订单留言（客服）：顾客、商家（以及后续加入的外卖员）围绕一笔订单沟通。
 * 「这笔订单跟你有没有关系」由 OrderMessageService 校验，越权 403。
 */
@RestController
public class OrderMessageController {

    @Autowired
    private OrderMessageService messageService;

    @Autowired
    private CurrentUser currentUser;

    /** 某个订单的全部留言（打开即标记为已读） */
    @GetMapping("/orders/{id}/messages")
    @PreAuthorize("hasAuthority('message:read')")
    public java.util.List<OrderMessage> list(@PathVariable int id) {
        return messageService.list(id, currentUser.id(), currentUser.has("order:read:all"));
    }

    /** 在某个订单下留言 */
    @PostMapping("/orders/{id}/messages")
    @PreAuthorize("hasAuthority('message:send')")
    public OrderMessage send(@PathVariable int id, @RequestBody Map<String, String> body) {
        return messageService.send(id, body == null ? null : body.get("content"),
                currentUser.id(), currentUser.has("order:read:all"));
    }

    /** 我关心的订单里各有几条未读留言：{ "订单id": 未读数, ... } */
    @GetMapping("/orders/messages/unread")
    @PreAuthorize("hasAuthority('message:read')")
    public Map<Integer, Integer> unread() {
        return messageService.unreadCount(currentUser.id(), currentUser.has("order:read:all"));
    }
}
