import http from './http'

/* ---------------- 菜品 ---------------- */

// 分页 + 搜索：{ items, total, page, size, pages }
export const pageDishes = (params) => http.get('/dishes', { params })

export const createDish = (data) => http.post('/dishes', data)

export const updateDish = (id, data) => http.put(`/dishes/${id}`, data)

export const deleteDish = (id) => http.delete(`/dishes/${id}`)

/* ---------------- 订单 ---------------- */

export const createOrder = (data) => http.post('/orders', data)

export const pageMyOrders = (params) => http.get('/orders/my', { params })

export const pageAllOrders = (params) => http.get('/orders', { params })

export const acceptOrder = (id) => http.post(`/orders/${id}/accept`)

export const completeOrder = (id) => http.post(`/orders/${id}/complete`)

export const rejectOrder = (id, reason) => http.post(`/orders/${id}/reject`, { reason })

export const cancelOrder = (id) => http.post(`/orders/${id}/cancel`)

// 管理员删除已结束的订单（已完成 / 已驳回 / 已取消）；进行中的订单后端返回 409
export const deleteOrder = (id) => http.delete(`/orders/${id}`)

/* ---------------- 外卖员配送 ---------------- */

// { available: 可接的配送订单, mine: 我接的配送订单 }
export const deliverableOrders = () => http.get('/orders/deliverable')

export const grabOrder = (id) => http.post(`/orders/${id}/grab`)

export const deliverOrder = (id) => http.post(`/orders/${id}/deliver`)

/* ---------------- 订单留言（客服） ---------------- */

export const listOrderMessages = (id) => http.get(`/orders/${id}/messages`)

export const sendOrderMessage = (id, content) => http.post(`/orders/${id}/messages`, { content })

// { "订单id": 未读条数, ... }
export const getUnreadMessages = () => http.get('/orders/messages/unread')

/* ---------------- 用户管理（管理员） ---------------- */

export const pageUsers = (params) => http.get('/users', { params })

export const updateUserRole = (id, roles) => http.put(`/users/${id}/roles`, { roles: Array.isArray(roles) ? roles : [roles] })

export const getRoleMatrix = () => http.get('/users/roles')

/* ---------------- 公告 ---------------- */

export const pageAnnouncements = (params) => http.get('/announcements', { params })

export const createAnnouncement = (data) => http.post('/announcements', data)

export const updateAnnouncement = (id, data) => http.put(`/announcements/${id}`, data)

export const deleteAnnouncement = (id) => http.delete(`/announcements/${id}`)

/* ---------------- 角色与权限 ---------------- */

export const listRoles = () => http.get('/roles')

export const listPermissions = () => http.get('/roles/permissions')

export const createRole = (data) => http.post('/roles', data)

export const updateRolePermissions = (id, permissions) => http.put(`/roles/${id}/permissions`, { permissions })

export const deleteRole = (id) => http.delete(`/roles/${id}`)