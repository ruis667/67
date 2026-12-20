<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option v-for="(v, k) in ORDER_STATUS" :key="k" :label="v.text" :value="k" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="搜索订单号 / 下单人 / 地址 / 备注" clearable style="width: 240px"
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
            <div class="detail-line" v-if="row.remark">备注：{{ row.remark }}</div>
            <div class="detail-line reject" v-if="row.rejectReason">驳回原因：{{ row.rejectReason }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="userName" label="下单人" width="110" />
      <el-table-column prop="address" label="配送地址" min-width="150" show-overflow-tooltip />
      <el-table-column label="外卖员" width="100">
        <template #default="{ row }">{{ row.riderName || '—' }}</template>
      </el-table-column>
      <el-table-column label="内容" min-width="200">
        <template #default="{ row }">
          {{ row.items.map((i) => `${i.dishName}×${i.quantity}`).join('、') }}
        </template>
      </el-table-column>
      <el-table-column label="金额" width="100">
        <template #default="{ row }">￥{{ Number(row.totalAmount).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small" :class="{ 'tag-pulse': row.status === 'PENDING' }">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="下单时间" width="170" />
      <el-table-column label="操作" width="290" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING'">
            <el-button size="small" type="success" @click="accept(row)">接单</el-button>
            <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
          </template>
          <el-button v-else-if="row.status === 'ACCEPTED'" size="small" type="primary" plain
                     @click="complete(row)">确认送达</el-button>
          <el-badge class="chat-badge" :value="unreadOf(row.id)" :hidden="!unreadOf(row.id)" :max="99">
            <el-button size="small" @click="openChat(row)">留言</el-button>
          </el-badge>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                   :page-size="query.size" :current-page="query.page" @current-change="onPageChange" />

    <el-dialog v-model="rejectVisible" title="驳回订单" width="420px">
      <el-input v-model="rejectReason" type="textarea" :rows="3" maxlength="200" show-word-limit
                placeholder="请填写驳回原因（必填，例如：菜品售罄）" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejecting" @click="confirmReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <OrderChat v-model="chatVisible" :order-id="chatOrder?.id" :title="chatTitle" @read="load" />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { pageAllOrders, acceptOrder, completeOrder, rejectOrder } from '../api/merchant'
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
  chatTitle.value = `订单留言 · ${row.userName || '顾客'} · ${row.orderNo}`
  chatVisible.value = true
}

const rejectVisible = ref(false)
const rejectReason = ref('')
const rejecting = ref(false)
const rejectTarget = ref(null)

const load = async () => {
  loading.value = true
  try {
    const { data } = await pageAllOrders(query)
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

const action = async (fn, row, msg) => {
  try {
    await fn(row.id)
    ElMessage.success(msg)
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  }
}

const accept = (row) => action(acceptOrder, row, '已接单')
const complete = (row) => action(completeOrder, row, '已送达')

const openReject = (row) => {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

const confirmReject = async () => {
  if (!rejectReason.value.trim()) {
    return ElMessage.warning('驳回原因不能为空')
  }
  rejecting.value = true
  try {
    await rejectOrder(rejectTarget.value.id, rejectReason.value.trim())
    ElMessage.success('已驳回')
    rejectVisible.value = false
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '驳回失败')
  } finally {
    rejecting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}
.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
.detail {
  padding: 8px 24px;
  background: #fafafa;
}
.detail-line {
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
}
.reject {
  color: #f56c6c;
}
.muted {
  color: #c0c4cc;
}
.chat-badge {
  margin-left: 10px;
}
</style>
