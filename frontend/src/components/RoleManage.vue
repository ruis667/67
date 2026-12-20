<template>
  <div class="role-page">
    <div class="page-heading">
      <div class="page-heading-copy">
        <div class="page-eyebrow">ACCESS CONTROL</div>
        <h1 class="page-title">角色管理</h1>
        <p class="page-subtitle">为不同角色配置清晰、合理的权限边界，保障平台有序运行。</p>
      </div>
      <div class="heading-stat"><strong>{{ roles.length }}</strong><span>系统角色</span></div>
    </div>
    <el-card shadow="never" class="panel-card role-panel">
    <div class="toolbar">
      <span class="title">角色 × 权限</span>
      <span class="tip">勾选后点「保存」，改动对已登录用户下一次请求立即生效</span>
    </div>

    <el-table :data="roles" v-loading="loading" border>
      <el-table-column prop="code" label="角色编码" width="130" />
      <el-table-column prop="name" label="名称" width="120" />
      <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
      <el-table-column label="权限（{{ allPermissions.length }} 项）" min-width="420">
        <template #default="{ row }">
          <el-checkbox-group v-model="row.permissions" size="small">
            <el-checkbox v-for="p in allPermissions" :key="p.code" :value="p.code" :label="p.code">
              {{ p.name }}
            </el-checkbox>
          </el-checkbox-group>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" :loading="savingId === row.id"
                     @click="save(row)">保存</el-button>
        </template>
      </el-table-column>
    </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listRoles, listPermissions, updateRolePermissions } from '../api/merchant'

const roles = ref([])
const allPermissions = ref([])
const loading = ref(false)
const savingId = ref(null)

const load = async () => {
  loading.value = true
  try {
    const [r, p] = await Promise.all([listRoles(), listPermissions()])
    roles.value = r.data.map((x) => ({ ...x, permissions: [...(x.permissions || [])] }))
    allPermissions.value = p.data
  } finally {
    loading.value = false
  }
}

const save = async (row) => {
  savingId.value = row.id
  try {
    await updateRolePermissions(row.id, row.permissions)
    ElMessage.success(`「${row.name}」权限已保存，立即生效`)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    savingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.role-panel { overflow: visible; }
.role-panel :deep(.el-card__body) { overflow-x: auto; }
.toolbar { display: flex; align-items: baseline; gap: 12px; margin-bottom: 18px; }
.title { font-size: 15px; font-weight: 800; }
.tip { color: var(--text-tertiary); font-size: 11px; }
.role-panel :deep(.el-checkbox) { margin: 3px 14px 3px 0; padding: 3px 8px; border-radius: 6px; background: #f7f8fa; }
.role-panel :deep(.el-checkbox__label) { font-size: 11px; }
@media (max-width: 600px) {
  .toolbar { align-items: flex-start; flex-direction: column; gap: 5px; }
}
</style>
