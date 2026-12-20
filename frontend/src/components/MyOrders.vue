<template>
  <div class="orders-page">
    <div class="page-heading">
      <div class="page-heading-copy">
        <div class="page-eyebrow">MY ORDERS</div>
        <h1 class="page-title">我的订单</h1>
        <p class="page-subtitle">查看每一份美味的配送进度，随时与商家、外卖员留言沟通。</p>
      </div>
      <div class="heading-stat"><strong>{{ total }}</strong><span>全部订单</span></div>
    </div>
    <el-card shadow="never" class="panel-card orders-panel">
    <div class="toolbar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option v-for="(v, k) in ORDER_STATUS" :key="k" :label="v.text" :value="k" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="搜索订单号 / 备注 / 地址" clearable style="width: 220px"
                @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <el-table :data="orders" v-loading="loading" stripe>
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="detail">
            <el-table :data="row.items" size="small" border>
              <el-table-column prop="dishName" label="菜品" />
              <el-table-column prop="price" label="单价" width="100">
                <template #default="{ row: it }">￥{{ Number(it.price).toFixed(2) }}</template>
              </el-table-column>
              <el-table-column prop="quantity" label="数量" width="80" />
              <el-table-column label="小计" width="100">
                <template #default="{ row: it }">￥{{ Number(it.subtotal).toFixed(2) }}</template>
              </el-table-column>
            </el-table>
            <div class="detail-line" v-if="row.address">配送地址：{{ row.address }}</div>
            <div class="detail-line" v-if="row.riderName">外卖员：{{ row.riderName }} <span class="muted">（可在「留言」里联系对方）</span></div>
            <div class="detail-line" v-if="row.remark">备注：{{ row.remark }}</div>
            <div class="detail-line reject" v-if="row.rejectReason">驳回原因：{{ row.rejectReason }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="订单号" min-width="180">
        <template #default="{ row }"><span class="order-no">{{ row.orderNo }}</span></template>
      </el-table-column>
      <el-table-column label="内容" min-width="200">
        <template #default="{ row }">
          {{ row.items.map((i) => `${i.dishName}×${i.quantity}`).join('、') }}
        </template>
      </el-table-column>
      <el-table-column label="金额" width="100">
        <template #default="{ row }"><span class="order-price">￥{{ Number(row.totalAmount).toFixed(2) }}</span></template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small" :class="{ 'tag-pulse': row.status === 'PENDING' }">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="下单时间" width="170" />
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'PENDING'" size="small" type="danger" plain
                     @click="cancel(row)">取消</el-button>
          <el-badge class="chat-badge" :value="unreadOf(row.id)" :hidden="!unreadOf(row.id)" :max="99">
            <el-button size="small" @click="openChat(row)">留言</el-button>
          </el-badge>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                   :page-size="query.size" :current-page="query.page" @current-change="onPageChange" />

    <OrderChat v-model="chatVisible" :order-id="chatOrder?.id" :title="chatTitle" @read="load" />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageMyOrders, cancelOrder } from '../api/merchant'
import OrderChat from './OrderChat.vue'
import { unreadOf } from '../store/unread'
import { ORDER_STATUS, statusText, statusType } from '../constants'

const query = reactive({ status: '', keyword: '', page: 1, size: 5 })
const orders = ref([])
const total = ref(0)
const loading = ref(false)

// 留言窗口：点「留言」时记住是哪笔订单
const chatVisible = ref(false)
const chatOrder = ref(null)
const chatTitle = ref('订单留言')

const openChat = (row) => {
  chatOrder.value = row
  chatTitle.value = `订单留言 · ${row.orderNo}`
  chatVisible.value = true
}

const load = async () => {
  loading.value = true
  try {
    const { data } = await pageMyOrders(query)
    orders.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const onPageChange = (p) => {
  query.page = p
  load()
}

const reset = () => {
  query.status = ''
  query.keyword = ''
  query.page = 1
  load()
}

const cancel = async (row) => {
  try {
    await ElMessageBox.confirm(`确定取消订单 ${row.orderNo} 吗？`, '取消订单', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await cancelOrder(row.id)
    ElMessage.success('已取消')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '取消失败')
  }
}

onMounted(load)
</script>

<style scoped>
.orders-panel { overflow: visible; }
.orders-panel :deep(.el-card__body) { overflow-x: auto; }
.toolbar { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; }
.order-no { color: #303542; font-family: "SFMono-Regular", Consolas, monospace; font-size: 12px; font-weight: 700; }
.order-price { color: #ef5b35; font-size: 14px; font-weight: 800; }
.pager { margin-top: 20px; justify-content: flex-end; }
.detail { padding: 14px 24px; border-radius: 12px; background: #f8f9fb; }
.detail-line { margin-top: 10px; color: #646b79; font-size: 12px; line-height: 1.7; }
.reject { color: #ef5350; }
.muted { color: #a5aab4; }
.chat-badge { margin-left: 8px; }
.chat-badge :deep(.el-badge__content) { border: 2px solid #fff; box-shadow: none; }
@media (max-width: 768px) {
  .orders-panel :deep(.el-card__body) { padding: 14px; }
  .toolbar :deep(.el-input), .toolbar :deep(.el-select) { width: 100% !important; }
}
</style>
