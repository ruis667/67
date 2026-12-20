<template>
  <div class="announcement-page">
    <div class="page-heading">
      <div class="page-heading-copy">
        <div class="page-eyebrow">LATEST NEWS</div>
        <h1 class="page-title">公告</h1>
        <p class="page-subtitle">及时了解平台动态与商家通知，重要消息不错过。</p>
      </div>
      <div class="heading-stat"><strong>{{ total }}</strong><span>全部公告</span></div>
    </div>
    <el-card shadow="never" class="panel-card announcement-panel">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索标题 / 内容" clearable style="width: 240px"
                @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button v-if="canManage" type="success" :icon="Plus" @click="openCreate">发布公告</el-button>
      <span class="tip" v-if="!canManage">公告由商家 / 管理员发布</span>
    </div>

    <el-empty v-if="!loading && !list.length" description="暂时没有公告" />

    <div v-for="a in list" :key="a.id" class="ann">
      <div class="ann-head">
        <div class="ann-title">
          {{ a.title }}
          <el-tag v-if="a.status === 'HIDDEN'" size="small" type="info">已隐藏</el-tag>
        </div>
        <div class="ann-meta">{{ a.publisherName }} · {{ a.createdAt }}</div>
      </div>
      <div class="ann-body">{{ a.content }}</div>
      <div v-if="canManage" class="ann-ops">
        <el-button size="small" @click="openEdit(a)">编辑</el-button>
        <el-button size="small" type="danger" plain @click="remove(a)">删除</el-button>
      </div>
    </div>

    <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                   :page-size="query.size" :current-page="query.page" @current-change="onPageChange" />

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑公告' : '发布公告'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="70px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="PUBLISHED">发布</el-radio>
            <el-radio value="HIDDEN">隐藏</el-radio>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageAnnouncements, createAnnouncement, updateAnnouncement, deleteAnnouncement } from '../api/merchant'

const props = defineProps({ permissions: { type: Array, default: () => [] } })
const canManage = computed(() => props.permissions.includes('announcement:manage'))

const query = reactive({ keyword: '', page: 1, size: 5 })
const list = ref([])
const total = ref(0)
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, title: '', content: '', status: 'PUBLISHED' })

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

const load = async () => {
  loading.value = true
  try {
    const { data } = await pageAnnouncements(query)
    list.value = data.items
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
  Object.assign(form, { id: null, title: '', content: '', status: 'PUBLISHED' })
  dialogVisible.value = true
}

const openEdit = (a) => {
  Object.assign(form, a)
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
    const payload = { title: form.title, content: form.content, status: form.status }
    if (form.id) {
      await updateAnnouncement(form.id, payload)
      ElMessage.success('已保存')
    } else {
      await createAnnouncement(payload)
      ElMessage.success('已发布')
    }
    dialogVisible.value = false
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const remove = async (a) => {
  try {
    await ElMessageBox.confirm(`确定删除「${a.title}」吗？`, '删除公告', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteAnnouncement(a.id)
    ElMessage.success('已删除')
    load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.announcement-panel { overflow: visible; }
.toolbar { display: flex; align-items: center; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; }
.tip { color: var(--text-tertiary); font-size: 11px; }
.ann { position: relative; margin-bottom: 12px; padding: 19px 20px 18px 23px; overflow: hidden; border: 1px solid #eff0f3; border-radius: 14px; background: #fbfcfd; transition: border-color .2s ease, background .2s ease, transform .2s ease; }
.ann::before { content: ""; position: absolute; left: 0; top: 18px; bottom: 18px; width: 3px; border-radius: 0 99px 99px 0; background: linear-gradient(#ff8a4a, #ff5c34); }
.ann:hover { border-color: #ffe0d2; background: #fffaf7; transform: translateX(2px); }
.ann-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; }
.ann-title { display: flex; align-items: center; gap: 8px; color: var(--text-primary); font-size: 15px; font-weight: 800; }
.ann-meta { flex-shrink: 0; color: var(--text-tertiary); font-size: 10px; white-space: nowrap; }
.ann-body { margin-top: 9px; color: var(--text-secondary); font-size: 12px; line-height: 1.8; white-space: pre-wrap; }
.ann-ops { margin-top: 12px; }
.pager { margin-top: 20px; justify-content: flex-end; }
@media (max-width: 600px) {
  .announcement-panel :deep(.el-card__body) { padding: 14px; }
  .toolbar :deep(.el-input) { width: 100% !important; }
  .ann-head { align-items: flex-start; flex-direction: column; gap: 5px; }
  .ann-meta { white-space: normal; }
}
</style>
