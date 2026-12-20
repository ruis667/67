<template>
  <el-dialog v-model="visible" :title="title" width="580px" append-to-body
             @opened="onOpen" @closed="onClose">
    <div ref="listRef" v-loading="loading" class="chat-list">
      <el-empty v-if="!loading && messages.length === 0" :image-size="60"
                description="还没有留言。配送问题、餐品要求都可以在这里沟通" />
      <div v-for="m in messages" :key="m.id" class="chat-row" :class="{ mine: m.mine }">
        <div class="bubble">
          <div class="meta">
            <span class="name">{{ m.senderName }}</span>
            <el-tag size="small" effect="plain" :type="roleType(m.senderRole)">{{ roleText(m.senderRole) }}</el-tag>
            <span class="time">{{ m.createdAt }}</span>
          </div>
          <div class="text">{{ m.content }}</div>
        </div>
      </div>
    </div>

    <div class="chat-input">
      <el-input v-model="draft" type="textarea" :rows="2" maxlength="500" show-word-limit resize="none"
                placeholder="输入留言（最多 500 字），Enter 发送，Shift + Enter 换行"
                @keydown.enter.exact.prevent="send" />
      <div class="chat-actions">
        <el-button type="primary" :loading="sending" :disabled="!draft.trim()" @click="send">发送</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listOrderMessages, sendOrderMessage } from '../api/merchant'
import { ROLE_TEXT, ROLE_TYPE } from '../constants'
import { refreshUnread } from '../store/unread'

const props = defineProps({
  orderId: { type: [Number, String], default: null },
  title: { type: String, default: '订单留言' }
})

const visible = defineModel({ type: Boolean, default: false })

const emit = defineEmits(['read'])

const messages = ref([])
const loading = ref(false)
const sending = ref(false)
const draft = ref('')
const listRef = ref(null)
let timer = null

const roleText = (role) => ROLE_TEXT[role] || role || '用户'
const roleType = (role) => ROLE_TYPE[role] || 'info'

const scrollToEnd = () => {
  nextTick(() => {
    if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
  })
}

const load = async () => {
  if (!props.orderId) return
  try {
    const { data } = await listOrderMessages(props.orderId)
    const hadMessages = messages.value.length > 0
    messages.value = Array.isArray(data) ? data : []
    if (!hadMessages || messages.value.length > 0) scrollToEnd()
    // 打开留言窗口即视为已读，刷新顶部未读角标
    refreshUnread()
    emit('read')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '留言加载失败')
  }
}

const send = async () => {
  const content = draft.value.trim()
  if (!content || sending.value) return
  sending.value = true
  try {
    await sendOrderMessage(props.orderId, content)
    draft.value = ''
    await load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '发送失败')
  } finally {
    sending.value = false
  }
}

const onOpen = () => {
  loading.value = true
  load().finally(() => { loading.value = false })
  // 每 5 秒拉一次新留言，对方回复后不用手动刷新
  timer = setInterval(load, 5000)
}

const onClose = () => {
  if (timer) clearInterval(timer)
  timer = null
}
</script>

<style scoped>
.chat-list {
  height: 340px;
  overflow-y: auto;
  padding: 18px;
  background: linear-gradient(145deg, #f8f9fb, #f5f6f8);
  border: 1px solid #eff0f3;
  border-radius: 16px;
  scrollbar-width: thin;
  scrollbar-color: #d8dbe1 transparent;
}
.chat-row {
  display: flex;
  margin-bottom: 12px;
}
.chat-row.mine {
  justify-content: flex-end;
}
.bubble {
  max-width: 78%;
  padding: 10px 13px;
  border: 1px solid rgba(31, 35, 48, 0.04);
  border-radius: 4px 15px 15px 15px;
  background: #fff;
  box-shadow: 0 4px 12px rgba(31, 35, 48, 0.045);
}
.chat-row.mine .bubble {
  border-color: #ffe1d3;
  border-radius: 15px 4px 15px 15px;
  background: #fff0e8;
}
.meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
}
.name {
  font-size: 12px;
  font-weight: 600;
  color: #303133;
}
.time {
  font-size: 11px;
  color: #c0c4cc;
}
.text {
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
  word-break: break-word;
  white-space: pre-wrap;
}
.chat-input {
  margin-top: 12px;
}
.chat-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
