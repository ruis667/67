<template>
  <div class="auth-page">
    <div class="auth-card anim-fade-up">
      <h2 class="auth-title">注册</h2>
      <p class="auth-sub">注册后可以点单；外卖员请选择「外卖员」身份</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
        <el-form-item prop="registerAs" class="role-item">
          <el-radio-group v-model="form.registerAs">
            <el-radio-button value="CUSTOMER">我要点单（顾客）</el-radio-button>
            <el-radio-button value="RIDER">我是外卖员</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名（3~20 个字符）" size="large" />
        </el-form-item>
        <el-form-item prop="nickname">
          <el-input v-model="form.nickname" placeholder="昵称（可不填）" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码（6~20 个字符）" size="large" show-password />
        </el-form-item>
        <el-form-item prop="confirm">
          <el-input v-model="form.confirm" type="password" placeholder="再输一次密码" size="large" show-password />
        </el-form-item>
        <el-button type="primary" size="large" class="auth-btn" :loading="loading" @click="submit">
          注 册
        </el-button>
      </el-form>

      <div class="auth-footer">
        <span>已经有账号了？</span>
        <el-link type="primary" @click="$emit('to-login')">去登录</el-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { register } from '../api/auth'

const emit = defineEmits(['registered', 'to-login'])

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', nickname: '', password: '', confirm: '', registerAs: 'CUSTOMER' })

const validateConfirm = (rule, value, callback) => {
  if (value !== form.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度为 3~20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6~20 个字符', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再输一次密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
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
    await register(form.username, form.password, form.nickname, form.registerAs)
    ElMessage.success('注册成功，请登录')
    emit('registered', form.username)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '注册失败')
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
  margin: 6px 0 18px;
  text-align: center;
  color: #909399;
  font-size: 13px;
}
.role-item {
  margin-bottom: 18px;
}
.role-item :deep(.el-form-item__content) {
  justify-content: center;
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
</style>
