import http, { getToken, setToken, clearToken } from './http'

// 用户登录：成功后把后端返回的 JWT 存进 localStorage
export const login = async (username, password) => {
  const response = await http.post('/auth/login', { username, password })
  const token = response.data && response.data.token
  if (!token) {
    throw new Error('登录响应里没有 token 字段')
  }
  setToken(token)
  return response
}

// 用户注册
export const register = (username, password, email) => {
  const body = { username, password }
  if (email) body.email = email
  return http.post('/auth/register', body)
}

// 用户登出：JWT 无状态，服务端只负责回一句话，真正要做的客户端删掉 token
export const logout = async () => {
  try {
    await http.post('/auth/logout')
  } catch (error) {
    // 网络错误 / token 已过期都不影响本地退出
  } finally {
    clearToken()
  }
}

// 获取当前登录用户（用于刷新页面后校验 token 是否还有效）
export const getCurrentUser = () => http.get('/auth/current')

// 本地是否存有 token（注意：只是"有"，是否有效要调 getCurrentUser 才知道）
export const hasToken = () => !!getToken()
