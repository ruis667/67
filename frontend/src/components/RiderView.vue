<template>
  <div>
    <el-card shadow="never" class="board">
      <template #header>
        <div class="head">
          <span class="title">🛵 我的配送</span>
          <span class="hint">已接单、等待送达的订单（每 5 秒自动刷新）</span>
        </div>
      </template>

      <el-table :data="board.mine" v-loading="loading" stripe empty-text="还没有接配送单，请到下方「可接的配送订单」接单">
        <el-table-column prop="orderNo" label="订单号" min-width="200" />
        <el-table-column prop="address" label="配送地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="内容" min-width="180">
          <template #default="{ row }">
            {{ row.items.map((i) => `${i.dishName}×${i.quantity}`).join('、') }}
          </template>
        </el-table-column>
        <el-table-column label="金额" width="90">
          <template #default="{ row }">￥{{ Number(row.totalAmount).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="success" @click="deliver(row)">确认送达</el-button>
            <el-badge class="chat-badge" :value="unreadOf(row.id)" :hidden="!unreadOf(row.id)" :max="99">
              <el-button size="small" @click="openChat(row)">留言</el-button>
            </el-badge>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" class="board">
      <template #header>
        <div class="head">
          <span class="title">📦 可接的配送订单</span>
          <span class="hint">商家已接单、等待外卖员取餐的订单</span>
        </div>
      </template>

      <el-table :data="board.available" v-loading="loading" stripe empty-text="暂无可接订单，商家接单后会自动出现在这里">
        <el-table-column prop="orderNo" label="订单号" min-width="200" />
        <el-table-column prop="userName" label="下单人" width="110" />
        <el-table-column prop="address" label="配送地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="内容" min-width="180">
          <template #default="{ row }">
            {{ row.items.map((i) => `${i.dishName}×${i.quantity}`).join('、') }}
          </template>
        </el-table-column>
        <el-table-column label="金额" width="90">
          <template #default="{ row }">￥{{ Number(row.totalAmount).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="160" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="grab(row)">接单</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <OrderChat v-model="chatVisible" :order-id="chatOrder?.id" :title="chatTitle" @read="load" />
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { deliverableOrders, grabOrder, deliverOrder } from '../api/merchant'
import OrderChat from './OrderChat.vue'
import { unreadOf } from '../store/unread'

const board = reactive({ available: [], mine: [] })
const loading = ref(false)
let timer = null

// 留言窗口：点「留言」时记住是哪笔订单
const chatVisible = ref(false)
const chatOrder = ref(null)
const chatTitle = ref('订单留言')

const load = async () => {
  loading.value = true
  try {
    const { data } = await deliverableOrders()
    board.available = data.available || []
    board.mine = data.mine || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '配送订单加载失败')
  } finally {
    loading.value = false
  }
}

const grab = async (row) => {
  try {
    await grabOrder(row.id)
    ElMessage.success('接单成功，请前往商家取餐')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '接单失败')
    load()
  }
}

const deliver = async (row) => {
  try {
    await deliverOrder(row.id)
    ElMessage.success('已确认送达')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  }
}

const openChat = (row) => {
  chatOrder.value = row
  chatTitle.value = `订单留言 · ${row.userName || '顾客'} · ${row.orderNo}`
  chatVisible.value = true
}

defineProps({ permissions: { type: Array, default: () => [] } })

onMounted(() => {
  load()
  timer = setInterval(load, 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.board {
  margin-bottom: 16px;
}
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.title {
  font-weight: 600;
  color: #303133;
}
.hint {
  font-size: 12px;
  color: #909399;
}
.chat-badge {
  margin-left: 10px;
}
</style>
