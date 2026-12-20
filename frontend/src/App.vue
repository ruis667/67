<template>
  <div v-if="!ready" class="boot">加载中…</div>

  <transition v-else-if="!user" name="page" mode="out-in">
    <Login v-if="view === 'login'" key="login" @success="onLogin" @to-register="view = 'register'" />
    <Register v-else key="register" @registered="onRegistered" @to-login="view = 'login'" />
  </transition>

  <el-container v-else class="layout">
    <el-header class="header">
      <div class="header-inner">
        <div class="brand">
          <span class="logo"><el-icon><Food /></el-icon></span>
          <span class="brand-copy">
            <strong>外卖点单系统</strong>
            <small>DELICIOUS, DELIVERED</small>
          </span>
        </div>

        <nav class="tabs" aria-label="主导航">
          <button
            v-for="t in tabs"
            :key="t.name"
            class="tab"
            :class="{ active: tab === t.name }"
            @click="switchTab(t.name)"
          >
            <el-badge v-if="['mine', 'manage', 'deliver'].includes(t.name)" class="tab-badge"
                      :value="unread.total" :hidden="unread.total <= 0" :max="99">
              <span class="tab-content">
                <el-icon><component :is="t.icon" /></el-icon>
                <span>{{ t.label }}</span>
              </span>
            </el-badge>
            <span v-else class="tab-content">
              <el-icon><component :is="t.icon" /></el-icon>
              <span>{{ t.label }}</span>
            </span>
          </button>
        </nav>

        <div class="user-box">
          <div class="avatar">{{ (user.nickname || user.username).slice(0, 1).toUpperCase() }}</div>
          <div class="user-meta">
            <span class="nickname">{{ user.nickname || user.username }}</span>
            <span class="user-role">{{ ROLE_TEXT[primaryRole] }}</span>
          </div>
          <el-button link class="logout-btn" @click="doLogout">
            <el-icon><SwitchButton /></el-icon>
            <span>退出登录</span>
          </el-button>
        </div>
      </div>
    </el-header>

    <el-main class="main">
      <div class="main-inner">
        <transition name="page" mode="out-in">
          <component :is="activeComponent" :key="tab" :permissions="user.permissions" @ordered="onOrdered" />
        </transition>
      </div>
    </el-main>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Food, Document, List, Van, Dish, User, Bell, Key, Trophy, SwitchButton } from '@element-plus/icons-vue'
import Login from './components/Login.vue'
import Register from './components/Register.vue'
import MenuView from './components/MenuView.vue'
import MyOrders from './components/MyOrders.vue'
import OrderManage from './components/OrderManage.vue'
import RiderView from './components/RiderView.vue'
import DishManage from './components/DishManage.vue'
import UserManage from './components/UserManage.vue'
import MiniGame from './components/MiniGame.vue'
import AnnouncementView from './components/AnnouncementView.vue'
import RoleManage from './components/RoleManage.vue'
import { getCurrentUser, logout, hasToken } from './api/auth'
import { ROLE_TEXT } from './constants'
import { unread, startUnreadPolling, stopUnreadPolling } from './store/unread'

const ready = ref(false)
const user = ref(null)
const view = ref('login')
const tab = ref('menu')

const can = (permission) => !!user.value && (user.value.permissions || []).includes(permission)

const primaryRole = computed(() => {
  if (!user.value) return 'CUSTOMER'
  if (user.value.roles && user.value.roles.length) return user.value.roles[0]
  return user.value.role || 'CUSTOMER'
})

// 按权限生成导航：有权限才显示（外卖员没有点单权限，所以看不到「点单」）
const tabs = computed(() => {
  const list = []
  if (can('dish:read')) list.push({ name: 'menu', label: '点单', component: MenuView, icon: Food })
  if (can('order:read:self')) list.push({ name: 'mine', label: '我的订单', component: MyOrders, icon: Document })
  if (can('order:read:all')) list.push({ name: 'manage', label: '订单管理', component: OrderManage, icon: List })
  if (can('order:read:deliver')) list.push({ name: 'deliver', label: '配送订单', component: RiderView, icon: Van })
  if (can('dish:create')) list.push({ name: 'dishes', label: '菜品管理', component: DishManage, icon: Dish })
  if (can('user:read')) list.push({ name: 'users', label: '用户管理', component: UserManage, icon: User })
  if (can('announcement:read')) list.push({ name: 'notice', label: '公告', component: AnnouncementView, icon: Bell })
  if (can('role:read')) list.push({ name: 'roles', label: '角色管理', component: RoleManage, icon: Key })
  if (can('user:manage')) list.push({ name: 'game', label: '小游戏', component: MiniGame, icon: Trophy })
  return list
})

const activeComponent = computed(() => {
  const hit = tabs.value.find((t) => t.name === tab.value)
  // 当前标签已不可用（例如权限被改）时，退回到第一个可用标签
  return hit ? hit.component : (tabs.value[0] || {}).component
})

const switchTab = (name) => {
  tab.value = name
  refreshUser()
}

const onOrdered = () => {
  if (can('order:read:self')) switchTab('mine')
}

const onLogin = (data) => {
  user.value = {
    username: data.username,
    nickname: data.nickname,
    role: data.role,
    roles: data.roles || [],
    permissions: data.permissions || []
  }
  tab.value = (tabs.value[0] || {}).name || 'menu'
  startUnreadPolling()
}

const onRegistered = () => {
  view.value = 'login'
}

const doLogout = async () => {
  await logout()
  stopUnreadPolling()
  user.value = null
  view.value = 'login'
  ElMessage.success('已退出登录')
}

// 切标签时刷新当前用户：管理员刚改过权限的话，这里能马上反映出来
const refreshUser = async () => {
  if (!hasToken()) return
  try {
    const { data } = await getCurrentUser()
    user.value = { ...data, permissions: data.permissions || [] }
    if (!tabs.value.some((t) => t.name === tab.value)) {
      tab.value = (tabs.value[0] || {}).name || 'menu'
    }
  } catch (e) {
    // 401 由拦截器统一处理
  }
}

const onAuthExpired = () => {
  stopUnreadPolling()
  user.value = null
  view.value = 'login'
  ElMessage.warning('登录已过期，请重新登录')
}

onMounted(async () => {
  window.addEventListener('auth-expired', onAuthExpired)
  if (hasToken()) {
    try {
      const { data } = await getCurrentUser()
      user.value = { ...data, permissions: data.permissions || [] }
      if (!tabs.value.some((t) => t.name === tab.value)) {
        tab.value = (tabs.value[0] || {}).name || 'menu'
      }
      // 登录状态下每 5 秒刷新一次订单留言的未读数
      startUnreadPolling()
    } catch (e) {
      user.value = null
    }
  }
  ready.value = true
})

onUnmounted(() => {
  window.removeEventListener('auth-expired', onAuthExpired)
  stopUnreadPolling()
})
</script>

<style scoped>
.boot {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary);
  background: var(--page-bg);
}
.layout {
  min-height: 100vh;
  background:
    radial-gradient(circle at 8% 0%, rgba(255, 183, 77, 0.09), transparent 28%),
    var(--page-bg);
}
.header {
  position: sticky;
  top: 0;
  z-index: 20;
  height: 78px;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.88);
  border-bottom: 1px solid rgba(31, 35, 48, 0.06);
  box-shadow: 0 8px 30px rgba(31, 35, 48, 0.035);
  backdrop-filter: blur(18px);
}
.header-inner {
  width: 100%;
  max-width: 1480px;
  height: 100%;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 28px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-shrink: 0;
}
.logo {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  color: #fff;
  font-size: 23px;
  background: linear-gradient(145deg, #ff8a3d, #ff5a36);
  box-shadow: 0 8px 18px rgba(255, 100, 50, 0.25);
  transform: rotate(-4deg);
}
.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  white-space: nowrap;
}
.brand-copy strong {
  color: var(--text-primary);
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 0.02em;
}
.brand-copy small {
  color: var(--text-tertiary);
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 0.16em;
}
.tabs {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 5px;
  flex: 1;
  overflow-x: auto;
  scrollbar-width: none;
}
.tabs::-webkit-scrollbar {
  display: none;
}
.tab {
  position: relative;
  flex-shrink: 0;
  border: none;
  background: transparent;
  padding: 10px 13px;
  color: var(--text-secondary);
  cursor: pointer;
  border-radius: 12px;
  transition: color 0.2s ease, background-color 0.2s ease, transform 0.2s ease;
}
.tab-content {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  line-height: 20px;
  white-space: nowrap;
}
.tab-content .el-icon {
  font-size: 16px;
}
.tab:hover {
  background: #fff5ef;
  color: var(--brand-primary);
}
.tab.active {
  color: var(--brand-primary);
  font-weight: 700;
  background: linear-gradient(135deg, #fff1e8, #fff7ed);
  box-shadow: inset 0 0 0 1px rgba(255, 106, 53, 0.07);
}
.tab.active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 3px;
  width: 16px;
  height: 3px;
  border-radius: 99px;
  background: var(--brand-primary);
  transform: translateX(-50%);
}
.user-box {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding-left: 18px;
  border-left: 1px solid var(--border-light);
}
.avatar {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  color: #9a431f;
  background: linear-gradient(145deg, #ffe5d5, #fff1d6);
  border: 2px solid #fff;
  box-shadow: 0 3px 10px rgba(120, 72, 35, 0.12);
  font-size: 14px;
  font-weight: 800;
}
.user-meta {
  display: flex;
  flex-direction: column;
  gap: 1px;
}
.nickname {
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}
.user-role {
  color: var(--text-tertiary);
  font-size: 11px;
}
.logout-btn {
  margin-left: 4px;
  color: var(--text-tertiary) !important;
  font-size: 12px !important;
}
.logout-btn:hover {
  color: var(--brand-primary) !important;
}
.tab-badge :deep(.el-badge__content) {
  transform: translate(85%, -30%);
  border: 2px solid #fff;
  box-shadow: none;
}
.main {
  padding: 26px 28px 44px;
}
.main-inner {
  width: 100%;
  max-width: 1480px;
  margin: 0 auto;
}
@media (max-width: 1100px) {
  .header { padding: 0 18px; }
  .header-inner { gap: 16px; }
  .brand-copy small { display: none; }
  .tab { padding: 9px 10px; }
  .tab-content .el-icon { display: none; }
  .user-meta { display: none; }
  .user-box { padding-left: 12px; }
}
@media (max-width: 768px) {
  .header {
    height: auto;
    min-height: 116px;
    padding: 12px 16px 0;
  }
  .header-inner {
    flex-wrap: wrap;
    gap: 10px;
  }
  .brand { flex: 1; }
  .logo { width: 36px; height: 36px; border-radius: 12px; font-size: 20px; }
  .brand-copy strong { font-size: 15px; }
  .user-box { border-left: 0; padding-left: 0; }
  .avatar { width: 32px; height: 32px; }
  .logout-btn span { display: none; }
  .tabs {
    order: 3;
    width: 100%;
    flex-basis: 100%;
    padding-bottom: 8px;
  }
  .tab { padding: 8px 12px; }
  .tab-content .el-icon { display: inline-flex; }
  .main { padding: 18px 14px 32px; }
}
</style>
