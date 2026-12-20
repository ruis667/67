<template>
  <div class="auth-page">
    <div class="auth-shell">
      <section class="register-intro">
        <div class="register-brand"><span><el-icon><Food /></el-icon></span>外卖点单系统</div>
        <div class="intro-copy">
          <small>JOIN THE GOOD FOOD</small>
          <h1>每一餐，<br />都值得期待。</h1>
          <p>创建账号，开启简单、安心的外卖体验。<br />无论点单还是配送，都有你的专属空间。</p>
        </div>
        <div class="role-preview">
          <div><span>🍽️</span><strong>顾客</strong><small>发现美食，轻松点单</small></div>
          <div><span>🛵</span><strong>外卖员</strong><small>高效接单，准时送达</small></div>
        </div>
      </section>

      <section class="register-form-section">
        <div class="auth-card anim-fade-up">
          <div class="mobile-brand"><span><el-icon><Food /></el-icon></span>外卖点单系统</div>
          <div class="auth-kicker">CREATE ACCOUNT</div>
          <h2 class="auth-title">创建账号</h2>
          <p class="auth-sub">注册后可以点单；外卖员请选择「外卖员」身份</p>

          <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
            <el-form-item prop="registerAs" class="role-item">
              <el-radio-group v-model="form.registerAs">
                <el-radio-button value="CUSTOMER">我要点单（顾客）</el-radio-button>
                <el-radio-button value="RIDER">我是外卖员</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item prop="username">
              <el-input v-model="form.username" placeholder="用户名（3~20 个字符）" size="large" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input v-model="form.nickname" placeholder="昵称（可不填）" size="large" :prefix-icon="Postcard" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="form.password" type="password" placeholder="密码（6~20 个字符）" size="large" show-password :prefix-icon="Lock" />
            </el-form-item>
            <el-form-item prop="confirm">
              <el-input v-model="form.confirm" type="password" placeholder="再输一次密码" size="large" show-password :prefix-icon="CircleCheck" />
            </el-form-item>
            <el-button type="primary" size="large" class="auth-btn" :loading="loading" @click="submit">
              注册<el-icon class="btn-arrow"><ArrowRight /></el-icon>
            </el-button>
          </el-form>

          <div class="auth-footer">
            <span>已经有账号了？</span>
            <el-link type="primary" @click="$emit('to-login')">去登录</el-link>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Food, User, Postcard, Lock, CircleCheck, ArrowRight } from '@element-plus/icons-vue'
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
.auth-page { min-height: 100vh; padding: 24px; display: grid; place-items: center; background: #f7f8fa; }
.auth-shell { width: min(1060px, 100%); min-height: 700px; display: grid; grid-template-columns: 0.95fr 1.05fr; overflow: hidden; border: 1px solid rgba(31, 35, 48, 0.06); border-radius: 30px; background: #fff; box-shadow: 0 28px 80px rgba(31, 35, 48, 0.1); }
.register-intro { position: relative; isolation: isolate; overflow: hidden; padding: 40px 44px; display: flex; flex-direction: column; color: #fff; background: radial-gradient(circle at 90% 10%, rgba(255, 226, 157, 0.35), transparent 28%), linear-gradient(145deg, #fa7b3e, #ed4d31 72%); }
.register-intro::after { content: ""; position: absolute; z-index: -1; right: -140px; bottom: -130px; width: 360px; height: 360px; border: 1px solid rgba(255,255,255,.16); border-radius: 50%; box-shadow: 0 0 0 60px rgba(255,255,255,.035), 0 0 0 120px rgba(255,255,255,.025); }
.register-brand, .mobile-brand { display: flex; align-items: center; gap: 11px; font-size: 16px; font-weight: 800; }
.register-brand > span, .mobile-brand > span { width: 40px; height: 40px; display: grid; place-items: center; border-radius: 13px; color: #f45c35; background: #fff; font-size: 22px; transform: rotate(-4deg); }
.intro-copy { margin-top: 84px; }
.intro-copy > small { color: rgba(255,255,255,.7); font-size: 10px; font-weight: 800; letter-spacing: .2em; }
.intro-copy h1 { margin-top: 14px; font-size: 44px; font-weight: 850; line-height: 1.22; letter-spacing: -.045em; }
.intro-copy p { margin-top: 18px; color: rgba(255,255,255,.78); font-size: 13px; line-height: 1.9; }
.role-preview { margin-top: auto; display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.role-preview > div { padding: 17px; display: flex; flex-direction: column; border: 1px solid rgba(255,255,255,.22); border-radius: 16px; background: rgba(255,255,255,.12); backdrop-filter: blur(10px); }
.role-preview span { margin-bottom: 12px; font-size: 26px; }
.role-preview strong { font-size: 13px; }
.role-preview small { margin-top: 4px; color: rgba(255,255,255,.68); font-size: 10px; }
.register-form-section { padding: 38px 58px; display: flex; align-items: center; }
.auth-card { width: 100%; }
.mobile-brand { display: none; }
.auth-kicker { margin-bottom: 9px; color: #ff6534; font-size: 10px; font-weight: 800; letter-spacing: .18em; }
.auth-title { color: #20232d; font-size: 30px; font-weight: 800; letter-spacing: -.04em; }
.auth-sub { margin: 8px 0 24px; color: #9297a3; font-size: 12px; line-height: 1.7; }
.role-item { margin-bottom: 18px; }
.role-item :deep(.el-form-item__content), .role-item :deep(.el-radio-group) { width: 100%; }
.role-item :deep(.el-radio-button) { width: 50%; }
.role-item :deep(.el-radio-button__inner) { width: 100%; padding: 13px 8px; border-radius: 0; box-shadow: none !important; }
.role-item :deep(.el-radio-button:first-child .el-radio-button__inner) { border-radius: 10px 0 0 10px; }
.role-item :deep(.el-radio-button:last-child .el-radio-button__inner) { border-radius: 0 10px 10px 0; }
.auth-card :deep(.el-form-item) { margin-bottom: 16px; }
.auth-card :deep(.el-input__wrapper) { min-height: 46px; background: #f8f9fb; }
.auth-btn { width: 100%; min-height: 46px; margin-top: 4px; letter-spacing: .08em; }
.btn-arrow { margin-left: 8px; }
.auth-footer { margin-top: 20px; text-align: center; color: #858b98; font-size: 13px; }
.auth-footer .el-link { margin-left: 4px; font-weight: 700; }
@media (max-width: 900px) {
  .auth-shell { grid-template-columns: .85fr 1.15fr; }
  .register-intro { padding: 32px; }
  .intro-copy h1 { font-size: 36px; }
  .role-preview { grid-template-columns: 1fr; }
  .role-preview > div:last-child { display: none; }
  .register-form-section { padding: 32px; }
}
@media (max-width: 680px) {
  .auth-page { padding: 0; background: #fff; }
  .auth-shell { min-height: 100vh; display: block; border: 0; border-radius: 0; box-shadow: none; }
  .register-intro { display: none; }
  .register-form-section { min-height: 100vh; padding: 32px 24px; }
  .auth-card { max-width: 420px; margin: 0 auto; }
  .mobile-brand { margin-bottom: 42px; display: flex; color: #242832; }
  .mobile-brand > span { color: #fff; background: linear-gradient(145deg, #ff8a3d, #ff5a36); }
}
</style>
