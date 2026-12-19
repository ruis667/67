<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索用户名 / 昵称" clearable style="width: 220px"
                @keyup.enter="load" />
      <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 140px">
        <el-option v-for="(text, role) in ROLE_TEXT" :key="role" :label="text" :value="role" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 12px"
              title="改角色即时生效：对方不需要重新登录，下一次请求就会按新权限执行（可现场演示）" />

    <el-table :data="users" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" min-width="120" />
      <el-table-column prop="nickname" label="昵称" min-width="120" />
      <el-table-column label="当前角色" width="110">
        <template #default="{ row }">
          <el-tag :type="ROLE_TYPE[row.role]" size="small">{{ ROLE_TEXT[row.role] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="改为" width="170">
        <template #default="{ row }">
          <el-select :model-value="row.role" size="small" style="width: 130px"
                     @change="(role) => changeRole(row, role)">
            <el-option v-for="(text, role) in ROLE_TEXT" :key="role" :label="text" :value="role" />
          </el-select>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                   :page-size="query.size" :current-page="query.page" @current-change="onPageChange" />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageUsers, updateUserRole } from '../api/merchant'
import { ROLE_TEXT, ROLE_TYPE } from '../constants'

const query = reactive({ keyword: '', role: '', page: 1, size: 10 })
const users = ref([])
const total = ref(0)
const loading = ref(false)

const load = async () => {
  loading.value = true
  try {
    const { data } = await pageUsers(query)
    users.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const onPageChange = (p) => {
  query.page = p
  load()
}

const changeRole = async (row, role) => {
  if (role === row.role) return
  try {
    await ElMessageBox.confirm(
      `把「${row.nickname || row.username}」从 ${ROLE_TEXT[row.role]} 改成 ${ROLE_TEXT[role]}？改完对方不用重新登录，下一次请求立刻生效。`,
      '修改角色',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await updateUserRole(row.id, [role])
    ElMessage.success('角色已更新')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '修改失败')
    load()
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
</style>
