import axios from 'axios'

// token 存在 localStorage：刷新页面还能自动登录（JWT 无状态，登录态只能由客户端保存）
export const TOKEN_KEY = 'canteen_token'

export const getToken = () => localStorage.getItem(TOKEN_KEY) || ''
export const setToken = (token) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

const http = axios.create({
  baseURL: '/restCase2',
  timeout: 10000
})

// 每个请求自动带 Authorization: Bearer <token>
http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 401 = token 失效/已退出 → 清掉本地 token，通知 App 回登录页
http.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      clearToken()
      window.dispatchEvent(new CustomEvent('auth-expired'))
    }
    return Promise.reject(error)
  }
)

export default http
