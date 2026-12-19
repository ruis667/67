<template>
  <div>
    <el-row :gutter="16">
      <!-- 左侧：菜单 -->
      <el-col :span="16">
        <el-card shadow="never">
          <div class="toolbar">
            <el-input v-model="query.keyword" placeholder="搜索菜名 / 描述" clearable style="width: 220px"
                      @keyup.enter="load" />
            <el-select v-model="query.category" placeholder="全部类别" clearable style="width: 140px">
              <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
            </el-select>
            <el-checkbox v-model="query.onSaleOnly">只看在售</el-checkbox>
            <el-button type="primary" @click="load">查询</el-button>
          </div>

          <el-table :data="dishes" v-loading="loading" stripe>
            <el-table-column prop="name" label="菜品" min-width="120" />
            <el-table-column prop="category" label="类别" width="90" />
            <el-table-column prop="price" label="单价" width="90">
              <template #default="{ row }">￥{{ Number(row.price).toFixed(2) }}</template>
            </el-table-column>
            <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip />
            <el-table-column label="库存" width="100">
              <template #default="{ row }">
                <span v-if="row.stock === -1">不限量</span>
                <span v-else-if="row.stock === 0" class="sold-out">已售罄</span>
                <span v-else>剩 {{ row.stock }} 份</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === 'ON_SALE' ? 'success' : 'info'" size="small">
                  {{ row.status === 'ON_SALE' ? '在售' : '下架' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="primary" :disabled="row.status !== 'ON_SALE' || row.soldOut"
                           @click="add(row)">加入</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                         :page-size="query.size" :current-page="query.page"
                         @current-change="onPageChange" />
        </el-card>
      </el-col>

      <!-- 右侧：购物车 -->
      <el-col :span="8">
        <el-card shadow="never" class="cart">
          <template #header>
            <div class="cart-head">
              <span>我的点单</span>
              <el-button link type="danger" :disabled="!cart.length" @click="clear">清空</el-button>
            </div>
          </template>

          <el-empty v-if="!cart.length" description="还没有选菜" :image-size="80" />
          <div v-for="item in cart" :key="item.dishId" class="cart-row">
            <div class="cart-name">{{ item.name }}</div>
            <div class="cart-ops">
              <el-button size="small" circle :icon="Minus" @click="dec(item)" />
              <span class="qty">{{ item.quantity }}</span>
              <el-button size="small" circle :icon="Plus" @click="inc(item)" />
              <span class="subtotal">￥{{ (item.price * item.quantity).toFixed(2) }}</span>
            </div>
          </div>

          <el-input v-model="address" placeholder="配送地址（必填）：例如 3 号楼 502" maxlength="200" show-word-limit
                    style="margin-top: 12px" />
          <el-input v-model="remark" placeholder="备注：少放辣 / 不要香菜…" maxlength="200" show-word-limit
                    style="margin-top: 12px" />

          <div class="cart-total">
            合计：<span class="money">￥{{ totalAmount }}</span>
          </div>
          <el-button type="primary" size="large" style="width: 100%" :loading="submitting"
                     :disabled="!cart.length" @click="submit">
            提交订单
          </el-button>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Minus, Plus } from '@element-plus/icons-vue'
import { pageDishes, createOrder } from '../api/merchant'

const emit = defineEmits(['ordered'])

const categories = ['荤菜', '素菜', '汤品', '主食', '饮品']
const query = reactive({ keyword: '', category: '', onSaleOnly: true, page: 1, size: 8 })
const dishes = ref([])
const total = ref(0)
const loading = ref(false)

const cart = ref([])
const remark = ref('')
const address = ref('')
const submitting = ref(false)

const totalAmount = computed(() =>
  cart.value.reduce((sum, i) => sum + i.price * i.quantity, 0).toFixed(2)
)

const load = async () => {
  loading.value = true
  try {
    const { data } = await pageDishes(query)
    dishes.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const onPageChange = (p) => {
  query.page = p
  load()
}

const add = (dish) => {
  const hit = cart.value.find((i) => i.dishId === dish.id)
  if (hit) {
    if (hit.quantity >= 99) return ElMessage.warning('单个菜品最多 99 份')
    hit.quantity += 1
  } else {
    cart.value.push({ dishId: dish.id, name: dish.name, price: Number(dish.price), quantity: 1 })
  }
}

const inc = (item) => {
  if (item.quantity >= 99) return ElMessage.warning('单个菜品最多 99 份')
  item.quantity += 1
}
const dec = (item) => {
  item.quantity -= 1
  if (item.quantity <= 0) cart.value = cart.value.filter((i) => i.dishId !== item.dishId)
}
const clear = () => {
  cart.value = []
  remark.value = ''
  address.value = ''
}

const submit = async () => {
  if (!address.value.trim()) {
    return ElMessage.warning('请填写配送地址')
  }
  submitting.value = true
  try {
    const payload = {
      items: cart.value.map((i) => ({ dishId: i.dishId, quantity: i.quantity })),
      remark: remark.value,
      address: address.value.trim()
    }
    const { data } = await createOrder(payload)
    ElMessage.success(`下单成功，订单号 ${data.orderNo}，合计 ￥${Number(data.totalAmount).toFixed(2)}，配送至：${data.address}`)
    clear()
    emit('ordered')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '下单失败')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
  flex-wrap: wrap;
}
.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
.cart-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.cart-row {
  padding: 10px 0;
  border-bottom: 1px dashed #ebeef5;
}
.cart-name {
  font-size: 14px;
  color: #303133;
  margin-bottom: 6px;
}
.cart-ops {
  display: flex;
  align-items: center;
  gap: 8px;
}
.qty {
  min-width: 20px;
  text-align: center;
}
.subtotal {
  margin-left: auto;
  color: #f56c6c;
  font-weight: 600;
}
.cart-total {
  margin: 14px 0;
  text-align: right;
  font-size: 14px;
}
.sold-out {
  color: #909399;
}
.money {
  color: #f56c6c;
  font-size: 20px;
  font-weight: 700;
}
</style>
