<template>
  <div class="menu-page">
    <section class="menu-hero">
      <div class="hero-copy">
        <div class="hero-eyebrow"><span></span>FRESH & DELICIOUS</div>
        <h1>今天想吃点什么？</h1>
        <p>精选好菜，新鲜现做。把喜欢的美味加入点单，剩下的交给我们。</p>
        <div class="hero-perks"><span>✓ 品质商家</span><span>✓ 快速配送</span><span>✓ 安心点单</span></div>
      </div>
      <div class="hero-art" aria-hidden="true">
        <div class="hero-plate">🍲</div>
        <div class="hero-float float-time"><strong>30<small>min</small></strong><span>准时送达</span></div>
        <div class="hero-float float-fresh"><span>🥬</span><div><strong>新鲜现做</strong><small>每一口都放心</small></div></div>
      </div>
    </section>

    <div class="menu-toolbar">
      <div class="search-box">
        <el-icon><Search /></el-icon>
        <el-input v-model="query.keyword" placeholder="搜索菜名 / 描述" clearable @keyup.enter="load" />
      </div>
      <el-select v-model="query.category" placeholder="全部类别" clearable class="category-select">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-checkbox v-model="query.onSaleOnly" class="sale-checkbox">只看在售</el-checkbox>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <el-row :gutter="22">
      <el-col :xs="24" :lg="16">
        <section class="menu-section">
          <div class="section-heading">
            <div><h2>精选菜品</h2><p>认真挑选，每一道都值得品尝</p></div>
            <span class="result-count">{{ total }} 道美味</span>
          </div>

          <div v-loading="loading" class="dish-grid">
            <article v-for="(dish, index) in dishes" :key="dish.id" class="dish-card anim-fade-up"
                     :class="[`anim-delay-${index % 3 + 1}`, { unavailable: dish.status !== 'ON_SALE' || dish.soldOut }]">
              <div class="dish-visual" :class="categoryClass(dish.category)">
                <span class="dish-emoji">{{ categoryEmoji(dish.category) }}</span>
                <span class="dish-category">{{ dish.category }}</span>
                <span v-if="dish.soldOut || dish.stock === 0" class="sold-badge">已售罄</span>
              </div>
              <div class="dish-info">
                <div class="dish-title-row">
                  <h3>{{ dish.name }}</h3>
                  <span class="dish-status" :class="{ off: dish.status !== 'ON_SALE' }">
                    {{ dish.status === 'ON_SALE' ? '在售' : '下架' }}
                  </span>
                </div>
                <p class="dish-description" :title="dish.description">{{ dish.description || '新鲜食材，用心制作' }}</p>
                <div class="stock-line">
                  <span v-if="dish.stock === -1">库存不限量</span>
                  <span v-else-if="dish.stock === 0" class="sold-out">今日已售罄</span>
                  <span v-else>仅剩 {{ dish.stock }} 份</span>
                </div>
                <div class="dish-footer">
                  <strong class="dish-price"><small>￥</small>{{ Number(dish.price).toFixed(2) }}</strong>
                  <el-button size="small" type="primary" round :icon="Plus"
                             :disabled="dish.status !== 'ON_SALE' || dish.soldOut" @click="add(dish)">加入</el-button>
                </div>
              </div>
            </article>
            <el-empty v-if="!loading && !dishes.length" class="grid-empty" description="没有找到相关菜品" />
          </div>

          <el-pagination class="pager" layout="total, prev, pager, next" :total="total"
                         :page-size="query.size" :current-page="query.page"
                         @current-change="onPageChange" />
        </section>
      </el-col>

      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="cart panel-card">
          <template #header>
            <div class="cart-head">
              <div class="cart-title"><span class="cart-icon"><el-icon><ShoppingCart /></el-icon></span><div><strong>我的点单</strong><small>美味即将抵达</small></div></div>
              <el-button link type="danger" :disabled="!cart.length" @click="clear">清空</el-button>
            </div>
          </template>

          <div v-if="!cart.length" class="cart-empty">
            <div class="empty-basket">🛒</div>
            <strong>还没有选菜</strong>
            <span>去挑选几道喜欢的美味吧</span>
          </div>
          <div v-else class="cart-list">
            <div v-for="item in cart" :key="item.dishId" class="cart-row">
              <div class="cart-item-top"><span class="cart-name">{{ item.name }}</span><span class="subtotal">￥{{ (item.price * item.quantity).toFixed(2) }}</span></div>
              <div class="cart-ops">
                <button class="qty-btn" aria-label="减少" @click="dec(item)"><el-icon><Minus /></el-icon></button>
                <span class="qty">{{ item.quantity }}</span>
                <button class="qty-btn plus" aria-label="增加" @click="inc(item)"><el-icon><Plus /></el-icon></button>
                <span class="unit-price">￥{{ Number(item.price).toFixed(2) }} / 份</span>
              </div>
            </div>
          </div>

          <div class="delivery-form" :class="{ muted: !cart.length }">
            <label><el-icon><Location /></el-icon>配送地址</label>
            <el-input v-model="address" placeholder="配送地址（必填）：例如 3 号楼 502" maxlength="200" show-word-limit />
            <label><el-icon><ChatLineSquare /></el-icon>留言</label>
            <el-input v-model="remark" placeholder="留言：少放辣 / 不要香菜…" maxlength="200" show-word-limit />
          </div>

          <div class="cart-summary"><span>共 {{ totalQuantity }} 份美味</span><div>合计<strong class="money"><small>￥</small>{{ totalAmount }}</strong></div></div>
          <el-button type="primary" size="large" class="submit-order" :loading="submitting"
                     :disabled="!cart.length" @click="submit">
            提交订单<el-icon><ArrowRight /></el-icon>
          </el-button>
          <div class="cart-assurance">安全点单 · 新鲜直达 · 全程可追踪</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Minus, Plus, Search, ShoppingCart, Location, ChatLineSquare, ArrowRight } from '@element-plus/icons-vue'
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
const totalQuantity = computed(() => cart.value.reduce((sum, i) => sum + i.quantity, 0))

const CATEGORY_VISUALS = {
  荤菜: { emoji: '🍗', className: 'meat' },
  素菜: { emoji: '🥗', className: 'vegetable' },
  汤品: { emoji: '🍲', className: 'soup' },
  主食: { emoji: '🍚', className: 'staple' },
  饮品: { emoji: '🧋', className: 'drink' }
}
const categoryEmoji = (category) => (CATEGORY_VISUALS[category] || { emoji: '🍽️' }).emoji
const categoryClass = (category) => (CATEGORY_VISUALS[category] || { className: 'default' }).className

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
.menu-hero {
  position: relative;
  isolation: isolate;
  min-height: 236px;
  margin-bottom: 20px;
  padding: 34px 42px;
  display: flex;
  overflow: hidden;
  border-radius: 24px;
  color: #fff;
  background:
    radial-gradient(circle at 76% 22%, rgba(255, 230, 169, 0.25), transparent 25%),
    linear-gradient(115deg, #f8793e 0%, #f35d35 48%, #e94a31 100%);
  box-shadow: 0 18px 40px rgba(224, 79, 43, 0.17);
}
.menu-hero::before { content: ""; position: absolute; z-index: -1; right: -90px; top: -210px; width: 540px; height: 540px; border: 1px solid rgba(255,255,255,.13); border-radius: 50%; box-shadow: 0 0 0 70px rgba(255,255,255,.035), 0 0 0 140px rgba(255,255,255,.025); }
.hero-copy { position: relative; z-index: 2; max-width: 580px; }
.hero-eyebrow { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; color: rgba(255,255,255,.72); font-size: 10px; font-weight: 800; letter-spacing: .2em; }
.hero-eyebrow span { width: 20px; height: 3px; border-radius: 99px; background: #ffe2a1; }
.hero-copy h1 { font-size: clamp(30px, 3.2vw, 42px); font-weight: 850; line-height: 1.2; letter-spacing: -.045em; }
.hero-copy > p { margin-top: 12px; color: rgba(255,255,255,.8); font-size: 13px; line-height: 1.8; }
.hero-perks { margin-top: 25px; display: flex; flex-wrap: wrap; gap: 18px; color: rgba(255,255,255,.88); font-size: 11px; }
.hero-art { position: absolute; right: 42px; top: 0; width: 360px; height: 100%; }
.hero-plate { position: absolute; right: 68px; top: 25px; width: 174px; height: 174px; display: grid; place-items: center; border: 1px solid rgba(255,255,255,.3); border-radius: 50%; background: rgba(255,255,255,.16); box-shadow: inset 0 0 0 14px rgba(255,255,255,.06), 0 22px 45px rgba(135,42,23,.16); backdrop-filter: blur(8px); font-size: 92px; transform: rotate(-6deg); }
.hero-float { position: absolute; border: 1px solid rgba(255,255,255,.4); background: rgba(255,255,255,.93); box-shadow: 0 14px 28px rgba(116,40,24,.16); color: #282b33; backdrop-filter: blur(10px); }
.float-time { right: 0; top: 28px; width: 78px; height: 78px; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: 20px; transform: rotate(5deg); }
.float-time strong { color: #f25b34; font-size: 24px; line-height: 1; }
.float-time strong small { margin-left: 2px; font-size: 10px; }
.float-time > span { margin-top: 6px; color: #8b909b; font-size: 9px; }
.float-fresh { left: 0; bottom: 27px; padding: 11px 15px; display: flex; align-items: center; gap: 9px; border-radius: 15px; transform: rotate(-3deg); }
.float-fresh > span { font-size: 25px; }
.float-fresh div { display: flex; flex-direction: column; gap: 3px; }
.float-fresh strong { font-size: 11px; }
.float-fresh small { color: #9297a2; font-size: 9px; }
.menu-toolbar { margin-bottom: 26px; padding: 12px 14px; display: flex; align-items: center; gap: 12px; border: 1px solid rgba(31,35,48,.055); border-radius: 17px; background: #fff; box-shadow: var(--shadow-soft); }
.search-box { min-width: 220px; flex: 1; display: flex; align-items: center; gap: 5px; padding-left: 10px; color: #a2a7b1; }
.search-box :deep(.el-input__wrapper) { background: transparent; box-shadow: none !important; }
.search-box :deep(.el-input__inner) { height: 36px; }
.category-select { width: 140px; }
.sale-checkbox { margin: 0 4px; flex-shrink: 0; }
.menu-section { min-width: 0; }
.section-heading { margin-bottom: 15px; display: flex; align-items: flex-end; justify-content: space-between; }
.section-heading h2 { font-size: 20px; font-weight: 800; letter-spacing: -.025em; }
.section-heading p { margin-top: 4px; color: var(--text-tertiary); font-size: 11px; }
.result-count { padding: 5px 10px; border-radius: 99px; color: #dd6039; background: #fff0e8; font-size: 10px; font-weight: 700; }
.dish-grid { min-height: 300px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; }
.dish-card { min-width: 0; overflow: hidden; border: 1px solid rgba(31,35,48,.055); border-radius: 18px; background: #fff; box-shadow: 0 8px 24px rgba(31,35,48,.04); transition: transform .25s ease, box-shadow .25s ease, border-color .25s ease; }
.dish-card:hover { border-color: rgba(255,101,52,.18); box-shadow: 0 16px 32px rgba(31,35,48,.09); transform: translateY(-4px); }
.dish-card.unavailable { filter: saturate(.55); }
.dish-visual { position: relative; height: 118px; display: grid; place-items: center; overflow: hidden; background: linear-gradient(145deg, #fff2e6, #ffe0c7); }
.dish-visual::before, .dish-visual::after { content: ""; position: absolute; border-radius: 50%; background: rgba(255,255,255,.32); }
.dish-visual::before { width: 120px; height: 120px; right: -35px; top: -55px; }
.dish-visual::after { width: 80px; height: 80px; left: -24px; bottom: -40px; }
.dish-visual.vegetable { background: linear-gradient(145deg, #eef8e9, #d9efcf); }
.dish-visual.soup { background: linear-gradient(145deg, #fff4dc, #ffe5b4); }
.dish-visual.staple { background: linear-gradient(145deg, #f3f0ff, #e3ddf6); }
.dish-visual.drink { background: linear-gradient(145deg, #eaf7fa, #d5ecf0); }
.dish-emoji { position: relative; z-index: 1; font-size: 62px; filter: drop-shadow(0 10px 8px rgba(88,61,33,.13)); transform: translateY(4px) rotate(-4deg); transition: transform .25s ease; }
.dish-card:hover .dish-emoji { transform: translateY(0) rotate(2deg) scale(1.06); }
.dish-category { position: absolute; left: 12px; top: 12px; z-index: 2; padding: 4px 9px; border: 1px solid rgba(255,255,255,.55); border-radius: 99px; color: #6f645c; background: rgba(255,255,255,.65); backdrop-filter: blur(6px); font-size: 9px; font-weight: 700; }
.sold-badge { position: absolute; right: 10px; top: 10px; z-index: 2; padding: 4px 8px; border-radius: 99px; color: #fff; background: rgba(52,55,64,.72); font-size: 9px; }
.dish-info { padding: 15px 16px 14px; }
.dish-title-row { display: flex; align-items: center; gap: 8px; }
.dish-title-row h3 { min-width: 0; flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 15px; font-weight: 800; }
.dish-status { flex-shrink: 0; color: #1a9c6b; font-size: 9px; font-weight: 700; }
.dish-status::before { content: ""; width: 5px; height: 5px; margin-right: 4px; display: inline-block; border-radius: 50%; background: currentColor; vertical-align: 1px; }
.dish-status.off { color: #9da2ac; }
.dish-description { margin-top: 7px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--text-secondary); font-size: 11px; }
.stock-line { margin-top: 7px; color: var(--text-tertiary); font-size: 10px; }
.sold-out { color: #b0b4bd; }
.dish-footer { margin-top: 12px; display: flex; align-items: center; justify-content: space-between; }
.dish-price { color: #f05732; font-size: 21px; font-weight: 850; letter-spacing: -.03em; }
.dish-price small { margin-right: 2px; font-size: 12px; }
.dish-footer .el-button { padding: 7px 14px; }
.grid-empty { grid-column: 1 / -1; }
.pager { margin-top: 20px; justify-content: flex-end; }
.cart { position: sticky; top: 100px; }
.cart :deep(.el-card__header) { padding: 18px 20px; }
.cart :deep(.el-card__body) { padding: 18px 20px 20px; }
.cart-head { display: flex; align-items: center; justify-content: space-between; }
.cart-title { display: flex; align-items: center; gap: 10px; }
.cart-icon { width: 36px; height: 36px; display: grid; place-items: center; border-radius: 11px; color: #f15d35; background: #fff0e8; font-size: 18px; }
.cart-title > div { display: flex; flex-direction: column; gap: 2px; }
.cart-title strong { font-size: 15px; font-weight: 800; }
.cart-title small { color: var(--text-tertiary); font-size: 9px; }
.cart-empty { padding: 28px 0 24px; display: flex; flex-direction: column; align-items: center; }
.empty-basket { width: 68px; height: 68px; display: grid; place-items: center; margin-bottom: 12px; border-radius: 22px; background: #f7f8fa; font-size: 33px; filter: grayscale(.25); }
.cart-empty strong { font-size: 13px; }
.cart-empty > span { margin-top: 5px; color: var(--text-tertiary); font-size: 10px; }
.cart-list { max-height: 262px; overflow-y: auto; }
.cart-row { padding: 11px 0; border-bottom: 1px dashed #eceef2; }
.cart-item-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.cart-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--text-primary); font-size: 12px; font-weight: 700; }
.subtotal { flex-shrink: 0; color: #ee5b35; font-size: 12px; font-weight: 800; }
.cart-ops { margin-top: 8px; display: flex; align-items: center; gap: 8px; }
.qty-btn { width: 23px; height: 23px; display: grid; place-items: center; border: 1px solid #e4e6eb; border-radius: 7px; color: #737986; background: #fff; cursor: pointer; }
.qty-btn.plus { border-color: #ff7549; color: #fff; background: #ff6b3d; }
.qty { min-width: 16px; text-align: center; font-size: 11px; font-weight: 800; }
.unit-price { margin-left: auto; color: var(--text-tertiary); font-size: 9px; }
.delivery-form { margin-top: 18px; }
.delivery-form label { margin: 12px 0 7px; display: flex; align-items: center; gap: 5px; color: #656b78; font-size: 11px; font-weight: 700; }
.delivery-form label:first-child { margin-top: 0; }
.delivery-form :deep(.el-input__wrapper) { background: #f8f9fb; }
.delivery-form :deep(.el-input__inner) { font-size: 11px; }
.delivery-form :deep(.el-input__count) { font-size: 8px; }
.delivery-form.muted { opacity: .65; }
.cart-summary { margin: 18px 0 14px; padding-top: 15px; border-top: 1px solid var(--border-light); }
.cart-summary > span { color: var(--text-tertiary); font-size: 10px; }
.cart-summary > div { margin-top: 5px; display: flex; align-items: flex-end; justify-content: space-between; color: var(--text-secondary); font-size: 12px; }
.money { color: #f05732; font-size: 28px; font-weight: 850; letter-spacing: -.04em; }
.money small { margin-right: 3px; font-size: 14px; }
.submit-order { width: 100%; min-height: 46px; }
.submit-order .el-icon { margin-left: 8px; }
.cart-assurance { margin-top: 12px; color: #a3a8b2; font-size: 9px; text-align: center; }
@media (max-width: 1200px) {
  .hero-art { right: 20px; width: 310px; }
  .hero-plate { right: 45px; width: 150px; height: 150px; font-size: 78px; }
  .float-fresh { left: 0; }
  .dish-grid { grid-template-columns: 1fr; }
}
@media (max-width: 991px) {
  .dish-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .cart { position: static; margin-top: 22px; }
}
@media (max-width: 768px) {
  .menu-hero { min-height: 230px; padding: 28px 24px; border-radius: 20px; }
  .hero-copy { max-width: 80%; }
  .hero-copy > p { font-size: 12px; }
  .hero-perks { gap: 10px; font-size: 9px; }
  .hero-art { right: -30px; width: 210px; opacity: .8; }
  .hero-plate { right: 20px; top: 44px; width: 125px; height: 125px; font-size: 64px; }
  .hero-float { display: none; }
  .menu-toolbar { flex-wrap: wrap; gap: 9px; }
  .search-box { flex-basis: 100%; min-width: 0; padding-left: 4px; border-bottom: 1px solid var(--border-light); }
  .category-select { flex: 1; min-width: 130px; }
  .sale-checkbox { margin-right: 0; }
}
@media (max-width: 540px) {
  .menu-hero { min-height: 218px; }
  .hero-copy { max-width: 100%; }
  .hero-copy > p { max-width: 78%; }
  .hero-art { right: -80px; opacity: .42; }
  .hero-perks span:last-child { display: none; }
  .dish-grid { grid-template-columns: 1fr; }
  .dish-visual { height: 132px; }
  .sale-checkbox { order: 3; }
}
</style>
