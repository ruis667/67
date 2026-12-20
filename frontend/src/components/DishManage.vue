<template>
  <div class="dish-manage-page">
    <div class="page-heading">
      <div class="page-heading-copy">
        <div class="page-eyebrow">MENU STUDIO</div>
        <h1 class="page-title">菜品管理</h1>
        <p class="page-subtitle">维护菜品、价格与库存，让顾客随时看到新鲜、准确的菜单。</p>
      </div>
      <div class="heading-stat"><strong>{{ total }}</strong><span>全部菜品</span></div>
    </div>
    <el-card shadow="never" class="panel-card dish-panel">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索菜名 / 描述" clearable style="width: 220px"
                @keyup.enter="load" />
      <el-select v-model="query.category" placeholder="全部类别" clearable style="width: 140px">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button type="success" :icon="Plus" @click="openCreate">新增菜品</el-button>
    </div>

    <el-table :data="dishes" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column label="菜品" min-width="120">
        <template #default="{ row }"><span class="dish-name">{{ row.name }}</span></template>
      </el-table-column>
      <el-table-column prop="category" label="类别" width="90" />
      <el-table-column prop="price" label="价格" width="100">
        <template #default="{ row }"><span class="dish-price">￥{{ Number(row.price).toFixed(2) }}</span></template>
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
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.status === 'ON_SALE' ? 'warning' : 'success'" plain
                     @click="toggle(row)">{{ row.status === 'ON_SALE' ? '下架' : '上架' }}</el-button>
          <el-button size="small" type="danger" plain @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                   :page-size="query.size" :current-page="query.page" @current-change="onPageChange" />

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜品' : '新增菜品'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" maxlength="100" />
        </el-form-item>
        <el-form-item label="类别" prop="category">
          <el-select v-model="form.category" placeholder="选择类别" style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="价格" prop="price">
          <el-input-number v-model="form.price" :min="0.5" :max="9999" :precision="2" :step="0.5"
                           style="width: 100%" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="库存">
          <el-input-number v-model="form.stock" :min="-1" :max="99999" :step="10" style="width: 100%" />
          <div class="stock-tip">填剩余份数，卖完自动显示「已售罄」；填 -1 表示不限量</div>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ON_SALE">在售</el-radio>
            <el-radio value="OFF_SALE">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageDishes, createDish, updateDish, deleteDish } from '../api/merchant'

const categories = ['荤菜', '素菜', '汤品', '主食', '饮品']
const query = reactive({ keyword: '', category: '', page: 1, size: 8 })
const dishes = ref([])
const total = ref(0)
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', category: '', price: 10, description: '', status: 'ON_SALE', stock: -1 })

const rules = {
  name: [{ required: true, message: '请输入菜品名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择类别', trigger: 'change' }],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }]
}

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

const openCreate = () => {
  Object.assign(form, { id: null, name: '', category: '', price: 10, description: '', status: 'ON_SALE', stock: -1 })
  dialogVisible.value = true
}

const openEdit = (row) => {
  Object.assign(form, { ...row, price: Number(row.price), stock: row.stock ?? -1 })
  dialogVisible.value = true
}

const save = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name,
      category: form.category,
      price: form.price,
      description: form.description,
      status: form.status,
      stock: form.stock
    }
    if (form.id) {
      await updateDish(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createDish(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const toggle = async (row) => {
  try {
    await updateDish(row.id, { ...row, status: row.status === 'ON_SALE' ? 'OFF_SALE' : 'ON_SALE' })
    ElMessage.success('已更新状态')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  }
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '删除菜品', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteDish(row.id)
    ElMessage.success('已删除')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.dish-panel { overflow: visible; }
.dish-panel :deep(.el-card__body) { overflow-x: auto; }
.toolbar { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; }
.toolbar .el-button:last-child { margin-left: auto; }
.dish-name { color: #303542; font-weight: 700; }
.dish-price { color: #ef5b35; font-size: 14px; font-weight: 800; }
.pager { margin-top: 20px; justify-content: flex-end; }
.sold-out { color: #9aa0ae; }
.stock-tip { margin-top: 6px; color: #9aa0ae; font-size: 11px; line-height: 1.5; }
@media (max-width: 768px) {
  .dish-panel :deep(.el-card__body) { padding: 14px; }
  .toolbar :deep(.el-input), .toolbar :deep(.el-select) { width: 100% !important; }
  .toolbar .el-button:last-child { margin-left: 0; }
}
</style>
