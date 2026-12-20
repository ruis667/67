<template>
  <div v-if="!ready" class="boot">加载中…</div>

  <transition v-else-if="!user" name="page" mode="out-in">
    <Login v-if="view === 'login'" key="login" @success="onLogin" @to-register="view = 'register'" />
    <Register v-else key="register" @registered="onRegistered" @to-login="view = 'login'" />
  </transition>

  <el-container v-else class="layout">
    <el-header class="header">
      <div class="brand">
        <span class="logo">🍚</span>
        <span>外卖点单系统</span>
      </div>

      <nav class="tabs">
        <button
          v-for="t in tabs"
          :key="t.name"
          class="tab"
          :class="{ active: tab === t.name }"
          @click="switchTab(t.name)"
        >
          <el-badge v-if="['mine', 'manage', 'deliver'].includes(t.name)" class="tab-badge"
                    :value="unread.total" :hidden="unread.total <= 0" :max="99">
            <span>{{ t.label }}</span>
          </el-badge>
          <span v-else>{{ t.label }}</span>
        </button>
      </nav>

      <div class="user-box">
        <el-tag :type="ROLE_TYPE[primaryRole]" size="small">{{ ROLE_TEXT[primaryRole] }}</el-tag>
        <span class="nickname">{{ user.nickname || user.username }}</span>
        <el-button link type="danger" @click="doLogout">退出登录</el-button>
      </div>
    </el-header>

    <el-main class="main">
      <transition name="page" mode="out-in">
        <component :is="activeComponent" :key="tab" :permissions="user.permissions" @ordered="onOrdered" />
      </transition>
    </el-main>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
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
import { ROLE_TEXT, ROLE_TYPE } from './constants'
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
  if (can('dish:read')) list.push({ name: 'menu', label: '点单', component: MenuView })
  if (can('order:read:self')) list.push({ name: 'mine', label: '我的订单', component: MyOrders })
  if (can('order:read:all')) list.push({ name: 'manage', label: '订单管理', component: OrderManage })
  if (can('order:read:deliver')) list.push({ name: 'deliver', label: '配送订单', component: RiderView })
  if (can('dish:create')) list.push({ name: 'dishes', label: '菜品管理', component: DishManage })
  if (can('user:read')) list.push({ name: 'users', label: '用户管理', component: UserManage })
  if (can('announcement:read')) list.push({ name: 'notice', label: '公告', component: AnnouncementView })
  if (can('role:read')) list.push({ name: 'roles', label: '角色管理', component: RoleManage })
  if (can('user:manage')) list.push({ name: 'game', label: '小游戏', component: MiniGame })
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
  color: #909399;
}
.layout {
  min-height: 100vh;
  background: #f5f6f8;
}
.header {
  display: flex;
  align-items: center;
  gap: 28px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  padding: 0 24px;
  height: 60px;
  position: sticky;
  top: 0;
  z-index: 10;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.03);
}
.brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 17px;
  font-weight: 700;
  color: #303133;
  white-space: nowrap;
}
.logo {
  display: inline-block;
  animation: bob 3s ease-in-out infinite;
}
@keyframes bob {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(-3px) rotate(-6deg); }
}
.tabs {
  display: flex;
  gap: 4px;
  flex: 1;
}
.tab {
  position: relative;
  border: none;
  background: transparent;
  padding: 8px 16px;
  font-size: 14px;
  color: #606266;
  cursor: pointer;
  border-radius: 8px;
  transition: color 0.2s ease, background-color 0.2s ease;
}
.tab:hover {
  background: #fff7ed;
  color: #ea580c;
}
.tab.active {
  color: #ea580c;
  font-weight: 600;
  background: #fff1e6;
}
.tab.active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -3px;
  width: 18px;
  height: 3px;
  border-radius: 2px;
  background: #ea580c;
  transform: translateX(-50%);
  animation: grow 0.25s ease-out;
}
@keyframes grow {
  from { width: 0; opacity: 0; }
  to { width: 18px; opacity: 1; }
}
.user-box {
  display: flex;
  align-items: center;
  gap: 10px;
}
.tab-badge :deep(.el-badge__content) {
  transform: translate(100%, -35%);
}
.nickname {
  color: #606266;
  font-size: 14px;
}
.main {
  padding: 18px 24px 32px;
}
</style>
