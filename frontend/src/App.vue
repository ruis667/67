<template>
  <div id="app">
    <!-- 未登录时显示登录或注册页面 -->
    <div v-if="!isLoggedIn">
      <Login v-if="currentView === 'login'" />
      <Register v-else-if="currentView === 'register'" />
    </div>

    <!-- 已登录时显示图书管理页面 -->
    <div v-else>
      <div class="content-header">
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <h1>图书管理</h1>
          <el-button type="danger" @click="handleLogout">退出登录</el-button>
        </div>
      </div>

      <div class="app-container">
      <div class="box">
        <div class="filter-container">
          <el-input 
            v-model="searchName" 
            placeholder="图书名称" 
            style="width: 200px;" 
            class="filter-item" 
            @keyup.enter="searchBook"
            clearable
          />
          <el-button class="dalfBut" @click="searchBook">查询</el-button>
          <el-button class="dalfBut" @click="resetSearch">显示全部</el-button>
          <el-button type="primary" class="butT" @click="openSave()">新建</el-button>
        </div>

        <el-table 
          size="small" 
          current-row-key="id" 
          :data="dataList" 
          stripe 
          highlight-current-row
          v-loading="loading"
        >
          <el-table-column type="index" align="center" label="序号" width="80"></el-table-column>
          <el-table-column prop="type" label="图书类别" align="center"></el-table-column>
          <el-table-column prop="name" label="图书名称" align="center"></el-table-column>
          <el-table-column prop="description" label="描述" align="center" show-overflow-tooltip></el-table-column>
          <el-table-column label="操作" align="center" width="180">
            <template #default="scope">
              <el-button type="primary" size="small" @click="openEdit(scope.row)">编辑</el-button>
              <el-button size="small" type="danger" @click="deleteBook(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-container">
          <el-pagination
            class="pagiantion"
            @current-change="handleCurrentChange"
            :current-page="pagination.currentPage"
            :page-size="pagination.pageSize"
            layout="total, prev, pager, next, jumper"
            :total="pagination.total"
          />
        </div>

        <!-- 新增图书弹层 -->
        <el-dialog 
          title="新增图书" 
          v-model="dialogFormVisible"
          width="600px"
        >
          <el-form 
            ref="dataAddFormRef" 
            :model="formData" 
            :rules="rules" 
            label-position="right" 
            label-width="100px"
          >
            <el-row>
              <el-col :span="12">
                <el-form-item label="图书类别" prop="type">
                  <el-input v-model="formData.type" placeholder="请输入图书类别"/>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="图书名称" prop="name">
                  <el-input v-model="formData.name" placeholder="请输入图书名称"/>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="描述">
                  <el-input 
                    v-model="formData.description" 
                    type="textarea" 
                    :rows="4"
                    placeholder="请输入描述"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
          <template #footer>
            <div class="dialog-footer">
              <el-button @click="dialogFormVisible = false">取消</el-button>
              <el-button type="primary" @click="saveBook()">确定</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 编辑图书弹层 -->
        <el-dialog 
          title="编辑图书" 
          v-model="dialogFormVisible4Edit"
          width="600px"
        >
          <el-form 
            ref="dataEditFormRef" 
            :model="formData" 
            :rules="rules" 
            label-position="right" 
            label-width="100px"
          >
            <el-row>
              <el-col :span="12">
                <el-form-item label="图书类别" prop="type">
                  <el-input v-model="formData.type" placeholder="请输入图书类别"/>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="图书名称" prop="name">
                  <el-input v-model="formData.name" placeholder="请输入图书名称"/>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row>
              <el-col :span="24">
                <el-form-item label="描述">
                  <el-input 
                    v-model="formData.description" 
                    type="textarea" 
                    :rows="4"
                    placeholder="请输入描述"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
          <template #footer>
            <div class="dialog-footer">
              <el-button @click="dialogFormVisible4Edit = false">取消</el-button>
              <el-button type="primary" @click="updateBook()">保存</el-button>
            </div>
          </template>
        </el-dialog>
      </div>
    </div>
  </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAllBooks, createBook, updateBookById, deleteBookById, searchBooksByName } from './api/books'
import { hasToken, logout, getCurrentUser } from './api/auth'
import Login from './components/Login.vue'
import Register from './components/Register.vue'

// 登录状态管理：本地有没有 JWT token
const isLoggedIn = ref(hasToken())
const currentView = ref('login') // 'login' 或 'register'

// 检查登录状态
const checkLoginStatus = () => {
  isLoggedIn.value = hasToken()
}

// 处理登录成功
const handleLoginSuccess = () => {
  // 登录成功后直接设置为已登录状态，确保自动跳转到图书管理页面
  isLoggedIn.value = true
  currentView.value = 'login'
  getAll()
}

// 处理注册成功
const handleRegisterSuccess = () => {
  // 注册成功后切换到登录页面
  switchToLogin()
}

// 切换到注册页面
const switchToRegister = () => {
  currentView.value = 'register'
}

// 切换到登录页面
const switchToLogin = () => {
  currentView.value = 'login'
}

// 处理退出登录
const handleLogout = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要退出登录吗？',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    await logout()
    isLoggedIn.value = false
    currentView.value = 'login'
    ElMessage.success('已退出登录')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('退出登录错误:', error)
      // 即使登出接口失败，也清除本地登录状态
      isLoggedIn.value = false
      currentView.value = 'login'
    }
  }
}

// 监听自定义事件
const handleLoginSuccessEvent = () => {
  handleLoginSuccess()
}

const handleRegisterSuccessEvent = () => {
  handleRegisterSuccess()
}

const handleSwitchToLogin = () => {
  switchToLogin()
}

const handleSwitchToRegister = () => {
  switchToRegister()
}

// 处理 token 失效（401 错误时）
const handleSessionCleared = () => {
  checkLoginStatus()
  if (!isLoggedIn.value) {
    currentView.value = 'login'
    ElMessage.warning('登录已过期，请重新登录')
  }
}

// 响应式数据
const dataList = ref([])
const searchName = ref('')
const isSearching = ref(false) // 标记是否处于搜索状态
const loading = ref(false)
const dialogFormVisible = ref(false)
const dialogFormVisible4Edit = ref(false)
const dataAddFormRef = ref(null)
const dataEditFormRef = ref(null)

const formData = reactive({
  id: null,
  type: '',
  name: '',
  description: ''
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 表单验证规则
const rules = {
  type: [
    { required: true, message: '请输入图书类别', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入图书名称', trigger: 'blur' }
  ]
}

// 重置表单
const resetForm = () => {
  formData.id = null
  formData.type = ''
  formData.name = ''
  formData.description = ''
  if (dataAddFormRef.value) {
    dataAddFormRef.value.clearValidate()
  }
  if (dataEditFormRef.value) {
    dataEditFormRef.value.clearValidate()
  }
}

// 弹出添加窗口
const openSave = () => {
  dialogFormVisible.value = true
  resetForm()
}

// 弹出编辑窗口
const openEdit = (row) => {
  if (!row) {
    ElMessage.error('无法获取行数据')
    return
  }
  dialogFormVisible4Edit.value = true
  formData.id = row.id
  formData.type = row.type || ''
  formData.name = row.name || ''
  formData.description = row.description || ''
}

// 添加图书
const saveBook = async () => {
  if (!dataAddFormRef.value) return
  
  try {
    await dataAddFormRef.value.validate()
    loading.value = true
    await createBook(formData)
    ElMessage.success('添加成功')
    dialogFormVisible.value = false
    // 如果处于搜索状态，保持搜索；否则显示全部
    if (isSearching.value && searchName.value) {
      await searchBook()
    } else {
      await getAll()
    }
  } catch (error) {
    if (error !== false) { // 表单验证失败时 error 为 false
      ElMessage.error('保存失败：' + (error.message || '未知错误'))
    }
  } finally {
    loading.value = false
  }
}

// 删除图书
const deleteBook = async (row) => {
  if (!row || !row.id) {
    ElMessage.error('无法获取图书信息')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要删除图书"${row.name}"吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    loading.value = true
    await deleteBookById(row.id)
    ElMessage.success('删除成功')
    // 如果处于搜索状态，保持搜索；否则显示全部
    if (isSearching.value && searchName.value) {
      await searchBook()
    } else {
      await getAll()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败：' + (error.message || '未知错误'))
    }
  } finally {
    loading.value = false
  }
}

// 更新图书
const updateBook = async () => {
  if (!dataEditFormRef.value) return
  
  try {
    await dataEditFormRef.value.validate()
    if (!formData.id) {
      ElMessage.error('无法获取图书ID')
      return
    }
    
    loading.value = true
    await updateBookById(formData.id, formData)
    ElMessage.success('更新成功')
    dialogFormVisible4Edit.value = false
    // 如果处于搜索状态，保持搜索；否则显示全部
    if (isSearching.value && searchName.value) {
      await searchBook()
    } else {
      await getAll()
    }
  } catch (error) {
    if (error !== false) {
      ElMessage.error('更新失败：' + (error.message || '未知错误'))
    }
  } finally {
    loading.value = false
  }
}

// 分页变化
const handleCurrentChange = (page) => {
  pagination.currentPage = page
  // 如果处于搜索状态，继续搜索；否则显示全部
  if (isSearching.value && searchName.value) {
    searchBook()
  } else {
    getAll()
  }
}

// 主页列表查询
const getAll = async () => {
  try {
    loading.value = true
    const response = await getAllBooks()
    dataList.value = response.data || []
    pagination.total = dataList.value.length
  } catch (error) {
    ElMessage.error('获取图书列表失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

// 按名称查询（模糊搜索）- 只有点击查询按钮才执行
const searchBook = async () => {
  if (!searchName.value || !searchName.value.trim()) {
    ElMessage.warning('请输入图书名称')
    return
  }
  
  try {
    loading.value = true
    pagination.currentPage = 1
    isSearching.value = true // 标记为搜索状态
    const response = await searchBooksByName(searchName.value.trim())
    dataList.value = response.data || []
    pagination.total = dataList.value.length
    if (dataList.value.length === 0) {
      ElMessage.info('未找到相关图书')
    }
  } catch (error) {
    ElMessage.error('搜索失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

// 重置搜索，显示全部
const resetSearch = () => {
  searchName.value = '' // 清除搜索框中的文字
  isSearching.value = false // 清除搜索状态
  pagination.currentPage = 1
  getAll() // 显示所有图书信息
}

// 组件挂载时执行
onMounted(() => {
  console.log('Vue 实例已挂载到 DOM')
  checkLoginStatus()

  // 本地有 token 只代表"可能登录过"：要问一下后端它是否还有效（过期/被篡改 → 401）
  if (isLoggedIn.value) {
    getCurrentUser()
      .then((res) => {
        console.log('当前登录用户：', res.data.username)
        getAll()
      })
      .catch(() => {
        // token 无效：http.js 的 401 拦截器已经清掉本地 token 了
        isLoggedIn.value = false
        currentView.value = 'login'
      })
  }

  // 监听自定义事件
  window.addEventListener('login-success', handleLoginSuccessEvent)
  window.addEventListener('register-success', handleRegisterSuccessEvent)
  window.addEventListener('switch-to-login', handleSwitchToLogin)
  window.addEventListener('switch-to-register', handleSwitchToRegister)
  window.addEventListener('session-cleared', handleSessionCleared)
})

// 组件卸载时清理事件监听
onUnmounted(() => {
  window.removeEventListener('login-success', handleLoginSuccessEvent)
  window.removeEventListener('register-success', handleRegisterSuccessEvent)
  window.removeEventListener('switch-to-login', handleSwitchToLogin)
  window.removeEventListener('switch-to-register', handleSwitchToRegister)
  window.removeEventListener('session-cleared', handleSessionCleared)
})
</script>

