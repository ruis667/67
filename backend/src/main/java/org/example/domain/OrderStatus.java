package org.example.domain;

import java.util.Map;
import java.util.Set;

/**
 * 订单状态机：只允许下面这几种流转，其余一律拒绝（后端返回 409）。
 *
 * <pre>
 *   下单 ──▶ PENDING（待接单）
 *              ├── 食堂接单 ──▶ ACCEPTED（已接单，备餐中）
 *              │                  └── 出餐完成 ──▶ COMPLETED
 *              ├── 食堂驳回 ──▶ REJECTED（带驳回原因）
 *              └── 学生取消 ──▶ CANCELLED
 * </pre>
 */
public final class OrderStatus {

    public static final String PENDING = "PENDING";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String COMPLETED = "COMPLETED";
    public static final String REJECTED = "REJECTED";
    public static final String CANCELLED = "CANCELLED";

    /** key: 当前状态 → value: 允许流转到的状态集合 */
    public static final Map<String, Set<String>> ALLOWED = Map.of(
            PENDING, Set.of(ACCEPTED, REJECTED, CANCELLED),
            ACCEPTED, Set.of(COMPLETED),
            COMPLETED, Set.of(),
            REJECTED, Set.of(),
            CANCELLED, Set.of()
    );

    private OrderStatus() {
    }

    public static boolean canTransition(String from, String to) {
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }

    public static boolean exists(String status) {
        return ALLOWED.containsKey(status);
    }
}
