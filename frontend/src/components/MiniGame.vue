<template>
  <el-card shadow="never" class="game-card panel-card">
    <div class="game-head">
      <div>
        <h3>🍳 外卖急单 · 10 秒打包</h3>
        <p class="sub">管理员专属小游戏：点中菜就算打包一份，点空扣一分，看你能上几份。</p>
      </div>
      <div class="scoreboard">
        <div class="score-item">
          <span class="label">得分</span>
          <span class="value">{{ score }}</span>
        </div>
        <div class="score-item">
          <span class="label">最高</span>
          <span class="value best">{{ best }}</span>
        </div>
        <div class="score-item">
          <span class="label">时间</span>
          <span class="value" :class="{ danger: timeLeft <= 3 && playing }">{{ timeLeft }}s</span>
        </div>
      </div>
    </div>

    <div ref="stage" class="stage" :class="{ playing }" @click.self="miss">
      <div class="hint" v-if="!playing && !finished">
        点「开始」后，菜会自己跳出来 —— 快点它
      </div>

      <div
        v-if="playing && dish"
        class="dish"
        :style="{ left: dish.x + '%', top: dish.y + '%' }"
        @click.stop="hit"
      >
        {{ dish.emoji }}
      </div>

      <div class="overlay" v-if="finished">
        <div class="result">
          <div class="result-title">{{ score >= 15 ? '🏆 打包神速！' : score >= 8 ? '👍 还行，算个熟练工' : '😅 手有点慢哦' }}</div>
          <div class="result-score">{{ score }} 份 / 10 秒</div>
          <el-button type="primary" size="large" @click="start">再来一局</el-button>
        </div>
      </div>
    </div>

    <div class="game-foot">
      <el-button type="primary" :disabled="playing" @click="start">开始 / 重来</el-button>
      <span class="tip">最高分存在本机浏览器（localStorage），换台电脑不共享</span>
    </div>
  </el-card>
</template>

<script setup>
import { onUnmounted, ref } from 'vue'

const EMOJIS = ['🍚', '🍜', '🍗', '🥗', '🍲', '🧋', '🥟', '🍤']
const DURATION = 10

const score = ref(0)
const best = ref(Number(localStorage.getItem('merchant_game_best') || 0))
const timeLeft = ref(DURATION)
const playing = ref(false)
const finished = ref(false)
const dish = ref(null)

let tickTimer = null
let moveTimer = null

const randomDish = () => ({
  emoji: EMOJIS[Math.floor(Math.random() * EMOJIS.length)],
  x: 6 + Math.random() * 82,
  y: 10 + Math.random() * 72
})

const start = () => {
  clearTimers()
  score.value = 0
  timeLeft.value = DURATION
  playing.value = true
  finished.value = false
  dish.value = randomDish()

  tickTimer = setInterval(() => {
    timeLeft.value -= 1
    if (timeLeft.value <= 0) end()
  }, 1000)

  moveTimer = setInterval(() => {
    dish.value = randomDish()
  }, 750)
}

const hit = () => {
  if (!playing.value) return
  score.value += 1
  dish.value = randomDish()
}

const miss = () => {
  if (!playing.value) return
  score.value = Math.max(0, score.value - 1)
}

const end = () => {
  clearTimers()
  playing.value = false
  finished.value = true
  dish.value = null
  if (score.value > best.value) {
    best.value = score.value
    localStorage.setItem('merchant_game_best', String(score.value))
  }
}

const clearTimers = () => {
  if (tickTimer) clearInterval(tickTimer)
  if (moveTimer) clearInterval(moveTimer)
  tickTimer = null
  moveTimer = null
}

onUnmounted(clearTimers)
</script>

<style scoped>
.game-card {
  max-width: 860px;
}
.game-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}
.game-head h3 {
  margin: 0 0 6px;
}
.sub {
  margin: 0;
  color: #909399;
  font-size: 13px;
}
.scoreboard {
  display: flex;
  gap: 18px;
}
.score-item {
  text-align: center;
}
.score-item .label {
  display: block;
  font-size: 12px;
  color: #909399;
}
.score-item .value {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}
.score-item .best {
  color: #e6a23c;
}
.danger {
  color: #f56c6c;
}
.stage {
  position: relative;
  height: 420px;
  margin: 16px 0;
  border-radius: 14px;
  background: radial-gradient(circle at 30% 20%, #fff7ed, #ffe4cc 60%, #ffd6b0);
  border: 1px dashed #f0c9a8;
  overflow: hidden;
  cursor: crosshair;
}
.stage.playing {
  cursor: pointer;
}
.hint {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #b98b62;
  font-size: 15px;
}
.dish {
  position: absolute;
  font-size: 44px;
  line-height: 1;
  cursor: pointer;
  user-select: none;
  animation: pop-in 0.18s ease-out;
  filter: drop-shadow(0 6px 10px rgba(0, 0, 0, 0.15));
  transition: left 0.15s ease, top 0.15s ease;
}
@keyframes pop-in {
  from { transform: scale(0.4); opacity: 0; }
  to { transform: scale(1); opacity: 1; }
}
.dish:active {
  transform: scale(1.2);
}
.overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(2px);
}
.result {
  text-align: center;
  animation: fade-up 0.3s ease-out;
}
.result-title {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}
.result-score {
  margin: 10px 0 16px;
  font-size: 16px;
  color: #606266;
}
.game-foot {
  display: flex;
  align-items: center;
  gap: 14px;
}
.tip {
  font-size: 12px;
  color: #b1b3b8;
}
</style>
