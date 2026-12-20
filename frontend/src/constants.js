// 订单状态 → 中文 + el-tag 类型
export const ORDER_STATUS = {
  PENDING: { text: '待接单', type: 'warning' },
  ACCEPTED: { text: '备餐中', type: 'primary' },
  COMPLETED: { text: '已完成', type: 'success' },
  REJECTED: { text: '已驳回', type: 'danger' },
  CANCELLED: { text: '已取消', type: 'info' }
}

export const ROLE_TEXT = {
  CUSTOMER: '顾客',
  MERCHANT: '商家',
  RIDER: '外卖员',
  ADMIN: '管理员',
  SYSTEM: '系统通知'
}

export const ROLE_TYPE = {
  CUSTOMER: 'info',
  MERCHANT: 'warning',
  RIDER: 'success',
  ADMIN: 'danger',
  SYSTEM: 'info'
}

export const statusText = (s) => (ORDER_STATUS[s] ? ORDER_STATUS[s].text : s)
export const statusType = (s) => (ORDER_STATUS[s] ? ORDER_STATUS[s].type : 'info')
