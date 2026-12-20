package org.example.domain;

/**
 * 订单留言（客服消息）：顾客、商家、外卖员围绕某一笔订单的沟通记录。
 * senderRole 为发消息时的角色（CUSTOMER / MERCHANT / RIDER / ADMIN / SYSTEM）。
 */
public class OrderMessage {

    private Integer id;
    private Integer orderId;
    private Integer senderId;
    private String senderName;
    private String senderRole;
    private String content;
    private String createdAt;
    /** 是不是当前登录用户自己发的（前端用来区分左右气泡） */
    private boolean mine;

    public boolean isMine() {
        return mine;
    }

    public void setMine(boolean mine) {
        this.mine = mine;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getSenderId() {
        return senderId;
    }

    public void setSenderId(Integer senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(String senderRole) {
        this.senderRole = senderRole;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
