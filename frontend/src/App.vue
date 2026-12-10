<template>
  <div v-if="!ready" class="boot">加载中…</div>

  <template v-else-if="!user">
    <Login v-if="view === 'login'" @success="onLogin" @to-register="view = 'register'" />
    <Register v-else @registered="onRegistered" @to-login="view = 'login'" />
  </template>

  <el-container v-else class="layout">
    <el-header class="header">
      <div class="brand">🍚 食堂点单系统</div>
      <div class="user-box">
        <el-tag :type="ROLE_TYPE[user.role]" size="small">{{ ROLE_TEXT[user.role] }}</el-tag>
        <span class="nickname">{{ user.nickname || user.username }}</span>
        <el-button link type="danger" @click="doLogout">退出登录</el-button>
      </div>
    </el-header>

    <el-main class="main">
      <el-tabs v-model="tab" @tab-change="refreshUser">
        <el-tab-pane label="点餐" name="menu">
          <MenuView @ordered="tab = can('order:read:self') ? 'mine' : 'menu'" />
        </el-tab-pane>

        <el-tab-pane v-if="can('order:read:self')" label="我的订单" name="mine">
          <MyOrders />
        </el-tab-pane>

        <el-tab-pane v-if="can('order:read:all')" label="订单管理" name="manage">
          <OrderManage />
        </el-tab-pane>

        <el-tab-pane v-if="can('dish:create')" label="菜品管理" name="dishes">
          <DishManage />
        </el-tab-pane>

        <el-tab-pane v-if="can('user:read')" label="用户管理" name="users">
          <UserManage />
        </el-tab-pane>
      </el-tabs>
    </el-main>
  </el-container>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import Login from './components/Login.vue'
import Register from './components/Register.vue'
import MenuView from './components/MenuView.vue'
import MyOrders from './components/MyOrders.vue'
import OrderManage from './components/OrderManage.vue'
import DishManage from './components/DishManage.vue'
import UserManage from './components/UserManage.vue'
import { getCurrentUser, logout, hasToken } from './api/auth'
import { ROLE_TEXT, ROLE_TYPE } from './constants'

const ready = ref(false)
const user = ref(null)
const view = ref('login')
const tab = ref('menu')

const can = (permission) => !!user.value && (user.value.permissions || []).includes(permission)

const onLogin = (data) => {
  user.value = {
    username: data.username,
    nickname: data.nickname,
    role: data.role,
    permissions: data.permissions || []
  }
  tab.value = 'menu'
}

const onRegistered = () => {
  view.value = 'login'
}

const doLogout = async () => {
  await logout()
  user.value = null
  view.value = 'login'
  ElMessage.success('已退出登录')
}

// 切标签时顺手刷新一次当前用户：管理员刚改过角色的话，这里能马上反映出来
const refreshUser = async () => {
  if (!hasToken()) return
  try {
    const { data } = await getCurrentUser()
    user.value = { ...data, permissions: data.permissions || [] }
  } catch (e) {
    // 401 由拦截器统一处理
  }
}

const onAuthExpired = () => {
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
    } catch (e) {
      user.value = null
    }
  }
  ready.value = true
})

onUnmounted(() => {
  window.removeEventListener('auth-expired', onAuthExpired)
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
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  padding: 0 24px;
  height: 56px;
}
.brand {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}
.user-box {
  display: flex;
  align-items: center;
  gap: 10px;
}
.nickname {
  color: #606266;
  font-size: 14px;
}
.main {
  padding: 16px 24px;
}
</style>
