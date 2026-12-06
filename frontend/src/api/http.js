import axios from 'axios'

// token 存在 localStorage 里：刷新页面后还能自动登录。
// （JWT 是无状态的，服务端不保存登录状态，所以"记住登录"这件事只能由客户端负责。）
export const TOKEN_KEY = 'book_token'

export const getToken = () => localStorage.getItem(TOKEN_KEY) || ''
export const setToken = (token) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

const http = axios.create({
  baseURL: '/restCase2',
  timeout: 10000
})

// 请求拦截器：每个请求自动带上 Authorization: Bearer <token>
http.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：token 过期 / 被篡改 / 没带 → 后端返回 401 → 清掉本地 token 并通知 App.vue
http.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      clearToken()
      window.dispatchEvent(new CustomEvent('session-cleared'))
    }
    return Promise.reject(error)
  }
)

export default http
