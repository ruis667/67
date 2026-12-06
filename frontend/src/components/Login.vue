<template>
  <div class="login-container">
    <div class="login-box">
      <h2 class="login-title">用户登录</h2>
      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="loginRules"
        label-width="80px"
        class="login-form"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            clearable
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
            clearable
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            @click="handleLogin"
            class="login-button"
          >
            登录
          </el-button>
        </el-form-item>
        <el-form-item>
          <div class="register-link">
            <span>还没有账号？</span>
            <el-link type="primary" @click="goToRegister">立即注册</el-link>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { login } from '../api/auth'

// 表单引用
const loginFormRef = ref(null)
const loading = ref(false)

// 登录表单数据
const loginForm = reactive({
  username: '',
  password: ''
})

// 表单验证规则
const loginRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

// 处理登录
const handleLogin = async () => {
  if (!loginFormRef.value) return

  try {
    // 表单验证
    await loginFormRef.value.validate()
    
    loading.value = true
    
    // 发送登录请求
    const response = await login(loginForm.username, loginForm.password)
    
    // 检查响应数据
    if (response.data) {
      // JWT 认证：api/auth.js 的 login() 已经把后端返回的 token 存进 localStorage，
      // 之后 http.js 的请求拦截器会自动加上 Authorization: Bearer <token>
      ElMessage.success('登录成功')
      
      // 登录成功后的操作，比如跳转到主页
      // 这里可以根据实际需求进行路由跳转
      // 例如：router.push('/') 或 window.location.href = '/'
      
      // 触发自定义事件，通知父组件登录成功
      window.dispatchEvent(new CustomEvent('login-success'))
    } else {
      ElMessage.error('登录失败：服务器响应异常')
    }
  } catch (error) {
    console.error('登录错误:', error)
    if (error.response) {
      // 服务器返回了错误响应
      const message = error.response.data?.message || error.response.data?.msg || '登录失败'
      ElMessage.error(message)
    } else if (error.request) {
      // 请求已发出但没有收到响应
      ElMessage.error('网络错误，请检查后端服务是否启动')
    } else {
      // 其他错误
      ElMessage.error('登录失败：' + (error.message || '未知错误'))
    }
  } finally {
    loading.value = false
  }
}

// 跳转到注册页面
const goToRegister = () => {
  // 触发自定义事件，通知父组件切换到注册页面
  window.dispatchEvent(new CustomEvent('switch-to-register'))
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-box {
  width: 400px;
  padding: 40px;
  background-color: #fff;
  border-radius: 8px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}

.login-title {
  text-align: center;
  margin-bottom: 30px;
  font-size: 28px;
  font-weight: 500;
  color: #303133;
}

.login-form {
  margin-top: 20px;
}

.login-button {
  width: 100%;
  margin-top: 10px;
}

.register-link {
  width: 100%;
  text-align: center;
  font-size: 14px;
  color: #606266;
}

.register-link span {
  margin-right: 8px;
}

:deep(.el-form-item__label) {
  font-weight: 500;
}

:deep(.el-input__wrapper) {
  border-radius: 4px;
}
</style>

