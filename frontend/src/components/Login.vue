<template>
  <div class="auth-page">
    <div class="auth-shell">
      <section class="auth-showcase">
        <div class="auth-brand">
          <span class="brand-mark"><el-icon><Food /></el-icon></span>
          <span>外卖点单系统</span>
        </div>
        <div class="showcase-copy">
          <div class="showcase-eyebrow">EVERY MEAL MATTERS</div>
          <h1>好味道，<br /><span>即刻送达。</span></h1>
          <p>把喜欢的美食装进口袋，从下单到送达，<br />每一步都简单、清晰、值得信赖。</p>
        </div>
        <div class="showcase-visual" aria-hidden="true">
          <div class="food-bubble">🍜</div>
          <div class="order-preview">
            <div class="preview-top">
              <span class="preview-icon"><el-icon><Van /></el-icon></span>
              <div><strong>美味正在路上</strong><span>外卖员已取餐，即将送达</span></div>
              <span class="live-dot"></span>
            </div>
            <div class="delivery-track"><span></span><i></i></div>
            <div class="preview-bottom"><span>商家备餐</span><span>骑手配送</span><span>确认送达</span></div>
          </div>
        </div>
        <div class="showcase-features">
          <span>新鲜现做</span><i></i><span>准时配送</span><i></i><span>安心点单</span>
        </div>
      </section>

      <section class="auth-form-section">
        <div class="auth-card anim-fade-up">
          <div class="mobile-brand"><span class="brand-mark"><el-icon><Food /></el-icon></span>外卖点单系统</div>
          <div class="auth-kicker">WELCOME BACK</div>
          <h2 class="auth-title">欢迎回来</h2>
          <p class="auth-sub">登录后开始点单，继续你的美食旅程</p>

          <el-form ref="formRef" :model="form" :rules="rules" label-width="0" @keyup.enter="submit">
            <el-form-item prop="username">
              <el-input v-model="form.username" placeholder="用户名" size="large" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="form.password" type="password" placeholder="密码" size="large"
                        show-password :prefix-icon="Lock" />
            </el-form-item>
            <el-button type="primary" size="large" class="auth-btn" :loading="loading" @click="submit">
              登录<el-icon class="btn-arrow"><ArrowRight /></el-icon>
            </el-button>
          </el-form>

          <div class="auth-footer">
            <span>还没有账号？</span>
            <el-link type="primary" @click="$emit('to-register')">立即注册</el-link>
          </div>

          <div class="auth-tip">
            <div class="demo-title"><span>演示账号</span><small>密码均为 abc123</small></div>
            <div class="demo-accounts">
              <span><b>顾客</b>customer</span>
              <span><b>商家</b>merchant</span>
              <span><b>外卖员</b>rider</span>
              <span><b>管理员</b>admin</span>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { User, Lock, Food, Van, ArrowRight } from '@element-plus/icons-vue'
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
  padding: 24px;
  display: grid;
  place-items: center;
  background: #f7f8fa;
}
.auth-shell {
  width: min(1120px, 100%);
  min-height: 680px;
  display: grid;
  grid-template-columns: 1.08fr 0.92fr;
  overflow: hidden;
  border: 1px solid rgba(31, 35, 48, 0.06);
  border-radius: 30px;
  background: #fff;
  box-shadow: 0 28px 80px rgba(31, 35, 48, 0.1);
}
.auth-showcase {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  padding: 40px 46px;
  display: flex;
  flex-direction: column;
  color: #fff;
  background:
    radial-gradient(circle at 82% 18%, rgba(255, 220, 149, 0.38), transparent 27%),
    radial-gradient(circle at 18% 88%, rgba(255, 183, 102, 0.25), transparent 30%),
    linear-gradient(145deg, #f9783d 0%, #f05532 55%, #de3e2b 100%);
}
.auth-showcase::before,
.auth-showcase::after {
  content: "";
  position: absolute;
  z-index: -1;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 50%;
}
.auth-showcase::before { width: 420px; height: 420px; right: -180px; top: -170px; }
.auth-showcase::after { width: 300px; height: 300px; left: -150px; bottom: -110px; }
.auth-brand,
.mobile-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  font-size: 16px;
  font-weight: 800;
  letter-spacing: 0.02em;
}
.brand-mark {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: 13px;
  color: #f45c35;
  background: #fff;
  box-shadow: 0 8px 20px rgba(114, 37, 20, 0.15);
  font-size: 22px;
  transform: rotate(-4deg);
}
.showcase-copy { margin-top: 72px; }
.showcase-eyebrow {
  margin-bottom: 14px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.22em;
}
.showcase-copy h1 {
  font-size: clamp(38px, 4vw, 52px);
  font-weight: 850;
  line-height: 1.18;
  letter-spacing: -0.045em;
}
.showcase-copy h1 span { color: #ffe5a3; }
.showcase-copy p {
  margin-top: 18px;
  color: rgba(255, 255, 255, 0.78);
  font-size: 13px;
  line-height: 1.9;
}
.showcase-visual {
  position: relative;
  min-height: 190px;
  margin-top: 22px;
}
.food-bubble {
  position: absolute;
  top: -18px;
  right: 24px;
  width: 116px;
  height: 116px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 38px;
  background: rgba(255, 255, 255, 0.16);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.25), 0 20px 40px rgba(126, 41, 22, 0.14);
  backdrop-filter: blur(10px);
  font-size: 64px;
  transform: rotate(7deg);
}
.order-preview {
  position: absolute;
  left: 0;
  right: 28px;
  bottom: 2px;
  padding: 18px 20px 15px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.93);
  box-shadow: 0 18px 40px rgba(111, 35, 20, 0.18);
  color: #282b33;
  backdrop-filter: blur(16px);
}
.preview-top { display: flex; align-items: center; gap: 11px; }
.preview-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 12px;
  color: #f45c35;
  background: #fff0e8;
  font-size: 20px;
}
.preview-top div { display: flex; flex-direction: column; gap: 3px; }
.preview-top strong { font-size: 13px; }
.preview-top div span { color: #9297a2; font-size: 10px; }
.live-dot {
  width: 8px;
  height: 8px;
  margin-left: auto;
  border-radius: 50%;
  background: #22b57f;
  box-shadow: 0 0 0 5px rgba(34, 181, 127, 0.12);
}
.delivery-track { position: relative; height: 4px; margin: 18px 5px 9px; border-radius: 99px; background: #eceef1; }
.delivery-track span { display: block; width: 72%; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #ff8b4b, #ff5c35); }
.delivery-track i { position: absolute; left: 69%; top: 50%; width: 12px; height: 12px; border: 3px solid #fff; border-radius: 50%; background: #ff6338; box-shadow: 0 2px 6px rgba(255, 99, 56, 0.35); transform: translateY(-50%); }
.preview-bottom { display: flex; justify-content: space-between; color: #9b9faa; font-size: 9px; }
.preview-bottom span:nth-child(2) { color: #f45c35; font-weight: 700; }
.showcase-features {
  margin-top: auto;
  display: flex;
  align-items: center;
  gap: 12px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 11px;
}
.showcase-features i { width: 3px; height: 3px; border-radius: 50%; background: rgba(255, 255, 255, 0.45); }
.auth-form-section {
  padding: 48px 58px 36px;
  display: flex;
  align-items: center;
  background: #fff;
}
.auth-card { width: 100%; }
.mobile-brand { display: none; }
.auth-kicker { margin-bottom: 9px; color: #ff6534; font-size: 10px; font-weight: 800; letter-spacing: 0.18em; }
.auth-title { color: #20232d; font-size: 30px; font-weight: 800; letter-spacing: -0.04em; }
.auth-sub { margin: 8px 0 30px; color: #9297a3; font-size: 13px; line-height: 1.7; }
.auth-card :deep(.el-form-item) { margin-bottom: 18px; }
.auth-card :deep(.el-input__wrapper) { min-height: 48px; background: #f8f9fb; }
.auth-btn { width: 100%; min-height: 48px; margin-top: 5px; font-size: 14px; letter-spacing: 0.08em; }
.btn-arrow { margin-left: 8px; }
.auth-footer { margin-top: 20px; text-align: center; color: #858b98; font-size: 13px; }
.auth-footer .el-link { margin-left: 4px; font-weight: 700; }
.auth-tip { margin-top: 26px; padding: 15px; border: 1px solid #eff0f3; border-radius: 14px; background: #fafbfc; }
.demo-title { display: flex; align-items: center; justify-content: space-between; color: #656b78; font-size: 11px; font-weight: 700; }
.demo-title small { color: #a0a5af; font-size: 10px; font-weight: 500; }
.demo-accounts { margin-top: 10px; display: grid; grid-template-columns: 1fr 1fr; gap: 7px 12px; }
.demo-accounts span { display: flex; align-items: center; gap: 6px; color: #8a909c; font-size: 10px; }
.demo-accounts b { min-width: 42px; padding: 3px 5px; border-radius: 5px; color: #db5a34; background: #fff0e9; font-size: 9px; text-align: center; }
@media (max-width: 900px) {
  .auth-page { padding: 16px; }
  .auth-shell { min-height: 640px; grid-template-columns: 1fr 1fr; }
  .auth-showcase { padding: 32px; }
  .showcase-copy { margin-top: 60px; }
  .showcase-copy h1 { font-size: 38px; }
  .showcase-copy p br { display: none; }
  .food-bubble { width: 94px; height: 94px; right: 6px; font-size: 50px; }
  .order-preview { right: 0; }
  .auth-form-section { padding: 36px; }
}
@media (max-width: 680px) {
  .auth-page { padding: 0; background: #fff; }
  .auth-shell { min-height: 100vh; display: block; border: 0; border-radius: 0; box-shadow: none; }
  .auth-showcase { display: none; }
  .auth-form-section { min-height: 100vh; padding: 36px 24px; }
  .auth-card { max-width: 420px; margin: 0 auto; }
  .mobile-brand { margin-bottom: 54px; display: flex; color: #242832; }
  .mobile-brand .brand-mark { color: #fff; background: linear-gradient(145deg, #ff8a3d, #ff5a36); }
}
</style>
