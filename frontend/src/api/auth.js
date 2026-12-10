import http, { getToken, setToken, clearToken } from './http'

// 登录：后端返回 { username, nickname, role, token, permissions }
export const login = async (username, password) => {
  const response = await http.post('/auth/login', { username, password })
  const data = response.data || {}
  if (!data.token) {
    throw new Error(data.message || '登录失败：没有拿到 token')
  }
  setToken(data.token)
  return data
}

// 注册（新用户一律是 CUSTOMER，角色只能由管理员改）
export const register = (username, password, nickname) => {
  const body = { username, password }
  if (nickname) body.nickname = nickname
  return http.post('/auth/register', body)
}

// 退出：先让后端把当前 token 拉黑，再清本地
export const logout = async () => {
  try {
    await http.post('/auth/logout')
  } catch (e) {
    // 网络错误 / token 已过期都不影响本地退出
  } finally {
    clearToken()
  }
}

export const getCurrentUser = () => http.get('/auth/current')

export const hasToken = () => !!getToken()
