<template>
  <div class="rider-page">
    <section class="rider-hero">
      <div class="rider-hero-copy">
        <div class="hero-eyebrow">RIDER WORKSPACE</div>
        <h1>配送工作台</h1>
        <p>每一单都及时，每一份都安心。合理规划路线，把美味准时送到顾客手中。</p>
        <span class="refresh-status"><i></i>订单每 5 秒自动刷新</span>
      </div>
      <div class="rider-stats">
        <div class="stat-card active"><span class="stat-icon"><el-icon><Van /></el-icon></span><div><strong>{{ board.mine.length }}</strong><small>正在配送</small></div></div>
        <div class="stat-card"><span class="stat-icon"><el-icon><Box /></el-icon></span><div><strong>{{ board.available.length }}</strong><small>等待接单</small></div></div>
        <div class="route-decoration" aria-hidden="true">🛵</div>
      </div>
    </section>

    <el-card shadow="never" class="board panel-card">
      <template #header>
        <div class="head">
          <div class="head-title"><span class="section-icon orange"><el-icon><Van /></el-icon></span><div><span class="title">我的配送</span><span class="hint">已接单、等待送达的订单</span></div></div>
          <span class="section-badge">{{ board.mine.length }} 单进行中</span>
        </div>
      </template>

      <el-table :data="board.mine" v-loading="loading" stripe empty-text="还没有接配送单，请到下方「可接的配送订单」接单">
        <el-table-column label="订单号" min-width="200">
          <template #default="{ row }"><span class="order-no">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="address" label="配送地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="内容" min-width="180">
          <template #default="{ row }">
            {{ row.items.map((i) => `${i.dishName}×${i.quantity}`).join('、') }}
          </template>
        </el-table-column>
        <el-table-column label="金额" width="90">
          <template #default="{ row }"><span class="order-price">￥{{ Number(row.totalAmount).toFixed(2) }}</span></template>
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

    <el-card shadow="never" class="board panel-card available-board">
      <template #header>
        <div class="head">
          <div class="head-title"><span class="section-icon green"><el-icon><Box /></el-icon></span><div><span class="title">可接的配送订单</span><span class="hint">商家已接单、等待外卖员取餐</span></div></div>
          <span class="section-badge green">{{ board.available.length }} 单可接</span>
        </div>
      </template>

      <el-table :data="board.available" v-loading="loading" stripe empty-text="暂无可接订单，商家接单后会自动出现在这里">
        <el-table-column label="订单号" min-width="200">
          <template #default="{ row }"><span class="order-no">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="userName" label="下单人" width="110" />
        <el-table-column prop="address" label="配送地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="内容" min-width="180">
          <template #default="{ row }">
            {{ row.items.map((i) => `${i.dishName}×${i.quantity}`).join('、') }}
          </template>
        </el-table-column>
        <el-table-column label="金额" width="90">
          <template #default="{ row }"><span class="order-price">￥{{ Number(row.totalAmount).toFixed(2) }}</span></template>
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
import { Van, Box } from '@element-plus/icons-vue'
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
.rider-hero { position: relative; isolation: isolate; min-height: 196px; margin-bottom: 22px; padding: 30px 36px; display: flex; align-items: center; justify-content: space-between; gap: 28px; overflow: hidden; border-radius: 24px; color: #fff; background: radial-gradient(circle at 82% 18%, rgba(255,190,114,.2), transparent 26%), linear-gradient(120deg, #252a36, #343b49 65%, #3d4553); box-shadow: 0 18px 38px rgba(30,35,46,.14); }
.rider-hero::after { content: ""; position: absolute; z-index: -1; right: -110px; top: -210px; width: 470px; height: 470px; border: 1px solid rgba(255,255,255,.08); border-radius: 50%; box-shadow: 0 0 0 65px rgba(255,255,255,.025), 0 0 0 130px rgba(255,255,255,.018); }
.rider-hero-copy { max-width: 590px; }
.hero-eyebrow { margin-bottom: 10px; color: #ffb26e; font-size: 10px; font-weight: 800; letter-spacing: .18em; }
.rider-hero h1 { font-size: 32px; font-weight: 850; letter-spacing: -.04em; }
.rider-hero-copy > p { margin-top: 10px; color: rgba(255,255,255,.65); font-size: 12px; line-height: 1.8; }
.refresh-status { margin-top: 19px; display: flex; align-items: center; gap: 7px; color: rgba(255,255,255,.55); font-size: 10px; }
.refresh-status i { width: 6px; height: 6px; border-radius: 50%; background: #42d7a0; box-shadow: 0 0 0 5px rgba(66,215,160,.09); animation: rider-pulse 2s ease infinite; }
@keyframes rider-pulse { 50% { box-shadow: 0 0 0 8px rgba(66,215,160,0); } }
.rider-stats { position: relative; min-width: 340px; display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.stat-card { position: relative; z-index: 1; padding: 16px; display: flex; align-items: center; gap: 12px; border: 1px solid rgba(255,255,255,.12); border-radius: 16px; background: rgba(255,255,255,.07); backdrop-filter: blur(12px); }
.stat-card.active { border-color: rgba(255,157,91,.25); background: rgba(255,123,62,.13); }
.stat-icon { width: 38px; height: 38px; display: grid; place-items: center; flex-shrink: 0; border-radius: 12px; color: #ffb47f; background: rgba(255,255,255,.09); font-size: 20px; }
.stat-card.active .stat-icon { color: #fff; background: #f87642; box-shadow: 0 7px 16px rgba(248,118,66,.22); }
.stat-card > div { display: flex; flex-direction: column; }
.stat-card strong { font-size: 25px; font-weight: 800; line-height: 1; }
.stat-card small { margin-top: 5px; color: rgba(255,255,255,.55); font-size: 10px; }
.route-decoration { position: absolute; right: -4px; bottom: -64px; opacity: .13; font-size: 90px; transform: rotate(-8deg); }
.board { margin-bottom: 20px; overflow: visible; }
.board :deep(.el-card__body) { overflow-x: auto; }
.head { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.head-title { display: flex; align-items: center; gap: 11px; }
.head-title > div { display: flex; flex-direction: column; gap: 3px; }
.section-icon { width: 38px; height: 38px; display: grid; place-items: center; border-radius: 12px; font-size: 19px; }
.section-icon.orange { color: #f16438; background: #fff0e8; }
.section-icon.green { color: #159d6c; background: #eaf8f1; }
.title { color: var(--text-primary); font-size: 15px; font-weight: 800; }
.hint { color: var(--text-tertiary); font-size: 10px; }
.section-badge { flex-shrink: 0; padding: 5px 10px; border-radius: 99px; color: #e75d33; background: #fff0e8; font-size: 10px; font-weight: 700; }
.section-badge.green { color: #138c62; background: #eaf8f1; }
.order-no { color: #303542; font-family: "SFMono-Regular", Consolas, monospace; font-size: 12px; font-weight: 700; }
.order-price { color: #ef5b35; font-size: 14px; font-weight: 800; }
.chat-badge { margin-left: 8px; }
.chat-badge :deep(.el-badge__content) { border: 2px solid #fff; box-shadow: none; }
.available-board { margin-bottom: 0; }
@media (max-width: 900px) {
  .rider-hero { align-items: flex-start; flex-direction: column; }
  .rider-stats { width: 100%; min-width: 0; max-width: 430px; }
  .route-decoration { display: none; }
}
@media (max-width: 600px) {
  .rider-hero { padding: 26px 22px; border-radius: 20px; }
  .rider-hero h1 { font-size: 28px; }
  .rider-stats { gap: 9px; }
  .stat-card { padding: 13px; gap: 9px; }
  .stat-icon { width: 32px; height: 32px; }
  .section-badge { display: none; }
}
</style>
