<template>
  <div class="auth-page">
    <div class="auth-card anim-fade-up">
      <h2 class="auth-title">外卖点单系统</h2>
      <p class="auth-sub">登录后开始点单</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" @keyup.enter="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" size="large" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" size="large"
                    show-password :prefix-icon="Lock" />
        </el-form-item>
        <el-button type="primary" size="large" class="auth-btn" :loading="loading" @click="submit">
          登 录
        </el-button>
      </el-form>

      <div class="auth-footer">
        <span>还没有账号？</span>
        <el-link type="primary" @click="$emit('to-register')">立即注册</el-link>
      </div>

      <div class="auth-tip">
        演示账号：admin / merchant / customer / rider，密码都是 abc123
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '../api/auth'

const emit = defineEmits(['success', 'to-register'])

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const submit = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    const data = await login(form.username, form.password)
    ElMessage.success(`欢迎回来，${data.nickname || data.username}`)
    emit('success', data)
  } catch (error) {
    const msg = error.response?.data?.message || error.message || '登录失败'
    ElMessage.error(msg)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ff9a44 0%, #fc6076 100%);
}
.auth-card {
  width: 380px;
  background: #fff;
  border-radius: 14px;
  padding: 36px 32px 24px;
  box-shadow: 0 18px 50px rgba(0, 0, 0, 0.18);
}
.auth-title {
  margin: 0;
  text-align: center;
  font-size: 24px;
  color: #303133;
}
.auth-sub {
  margin: 6px 0 26px;
  text-align: center;
  color: #909399;
  font-size: 13px;
}
.auth-btn {
  width: 100%;
  margin-top: 6px;
}
.auth-footer {
  margin-top: 18px;
  text-align: center;
  font-size: 14px;
  color: #606266;
}
.auth-tip {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed #ebeef5;
  font-size: 12px;
  color: #b1b3b8;
  text-align: center;
}
</style>
