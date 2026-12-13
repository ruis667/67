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

/* ---------------- 用户管理（管理员） ---------------- */

export const pageUsers = (params) => http.get('/users', { params })

export const updateUserRole = (id, roles) => http.put(`/users/${id}/roles`, { roles: Array.isArray(roles) ? roles : [roles] })

export const getRoleMatrix = () => http.get('/users/roles')
