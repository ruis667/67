import { reactive } from 'vue'
import { getUnreadMessages } from '../api/merchant'

// 订单留言未读数（全局共享）：各页面只读这里，App.vue 负责定时刷新。
// map 的 key 是订单 id，value 是未读条数。
export const unread = reactive({ map: {}, total: 0 })

let timer = null

export const setUnread = (map) => {
  unread.map = map || {}
  unread.total = Object.values(unread.map).reduce((sum, n) => sum + (Number(n) || 0), 0)
}

export const refreshUnread = async () => {
  try {
    const { data } = await getUnreadMessages()
    setUnread(data)
  } catch (e) {
    // 没有留言权限 / 网络波动都不影响页面，401 由拦截器统一处理
  }
}

export const startUnreadPolling = () => {
  if (timer) return
  refreshUnread()
  timer = setInterval(refreshUnread, 5000)
}

export const stopUnreadPolling = () => {
  if (timer) clearInterval(timer)
  timer = null
  setUnread({})
}

// 某笔订单的未读条数
export const unreadOf = (orderId) => Number(unread.map[orderId] || 0)
