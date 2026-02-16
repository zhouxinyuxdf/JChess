<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { engineApi } from '@/api/engine'
import type { AnalysisResult, EngineAnalysis, Position, PieceType } from '@/types'
import { parseUciMove, formatPvLineAsChinese, translateUciMove } from '@/utils/uciParser'
import { ArrowDown } from '@element-plus/icons-vue'

interface Props {
  fen: string
  board: (PieceType)[][]
  currentSide: 'red' | 'black'
  autoAnalyze?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  autoAnalyze: false
})

const emit = defineEmits<{
  'update:bestMove': [move: { from: Position; to: Position } | null]
  'update:ponderMove': [move: { from: Position; to: Position } | null]
  'update:score': [score: number | null]
}>()

const isEngineAvailable = ref(false)
const isAnalyzing = ref(false)
const analysisResult = ref<AnalysisResult | null>(null)
const error = ref<string | null>(null)
const depth = ref(20)
const multiPv = ref(2)
const autoAnalyze = ref(false) // Continuous auto-analysis toggle

// Additional engine options
const threads = ref(8)
const hash = ref(2048)
const showWDL = ref(false)

// Settings drawer state
const showAdvancedSettings = ref(false)

const lines = computed(() => analysisResult.value?.lines || [])
const bestMove = computed(() => analysisResult.value?.bestMove || '')

// Parse best move and ponder move for arrow display
const bestMovePosition = computed(() => {
  if (!analysisResult.value?.bestMove) return null
  return parseUciMove(analysisResult.value.bestMove)
})

const ponderMovePosition = computed(() => {
  // Get ponder move from second move in best PV line
  const pvLine = lines.value[0]?.pv
  if (pvLine && pvLine.length >= 2) {
    return parseUciMove(pvLine[1])
  }
  return null
})

const currentScore = computed(() => {
  const topLine = lines.value[0]
  if (!topLine) return null
  return topLine.scoreType === 'mate' 
    ? (topLine.score > 0 ? 10000 : -10000)
    : topLine.score
})

// Emit updates when analysis changes
watch(bestMovePosition, (move) => {
  emit('update:bestMove', move)
})

watch(ponderMovePosition, (move) => {
  emit('update:ponderMove', move)
})

watch(currentScore, (score) => {
  emit('update:score', score)
})

function formatScore(analysis: EngineAnalysis): string {
  if (analysis.scoreType === 'mate') {
    return analysis.score > 0 ? `M${analysis.score}` : `M${analysis.score}`
  }
  const score = analysis.score / 100
  return score > 0 ? `+${score.toFixed(2)}` : score.toFixed(2)
}

function getScoreClass(analysis: EngineAnalysis): string {
  if (analysis.scoreType === 'mate') {
    return analysis.score > 0 ? 'score-winning' : 'score-losing'
  }
  if (analysis.score > 100) return 'score-winning'
  if (analysis.score < -100) return 'score-losing'
  return 'score-equal'
}

function hasWdl(line: EngineAnalysis): boolean {
  return line.wdlWin != null && line.wdlDraw != null && line.wdlLoss != null
}

function wdlPct(perMille: number | undefined): string {
  if (perMille == null) return '—'
  return (perMille / 10).toFixed(1)
}

function formatPv(pv: string[]): string {
  // Translate UCI moves to Chinese notation
  if (props.board && pv.length > 0) {
    return formatPvLineAsChinese(pv, props.board, props.currentSide === 'red', 8)
  }
  return pv.slice(0, 8).join(' ')
}

// Translate best move to Chinese notation
const bestMoveChinese = computed(() => {
  if (!analysisResult.value?.bestMove || !props.board) return ''
  return translateUciMove(analysisResult.value.bestMove, props.board, props.currentSide === 'red')
})

async function checkEngineStatus() {
  try {
    const status = await engineApi.getStatus()
    isEngineAvailable.value = status.available
  } catch {
    isEngineAvailable.value = false
  }
}

async function startAnalysis() {
  if (!isEngineAvailable.value || isAnalyzing.value) return
  
  isAnalyzing.value = true
  error.value = null
  
  try {
    analysisResult.value = await engineApi.analyze(
      props.fen,
      depth.value,
      multiPv.value,
      undefined, // gameId
      threads.value,
      hash.value,
      showWDL.value
    )
  } catch (e: any) {
    error.value = e.message || 'Analysis failed'
  } finally {
    isAnalyzing.value = false
  }
}

async function stopAnalysis() {
  if (!isAnalyzing.value) return
  
  try {
    await engineApi.stopAnalysis()
    isAnalyzing.value = false
  } catch (e: any) {
    error.value = e.message || 'Failed to stop analysis'
  }
}

function handleAutoAnalyzeChange(enabled: boolean) {
  if (enabled && isEngineAvailable.value) {
    // Start analysis immediately when switching to auto mode
    startAnalysis()
  } else if (!enabled && isAnalyzing.value) {
    // Stop current analysis when switching to manual mode
    stopAnalysis()
  }
}

watch(() => props.fen, () => {
  if (autoAnalyze.value && isEngineAvailable.value) {
    // Auto-analyze on position change
    startAnalysis()
  } else if (!autoAnalyze.value) {
    // Clear results when not in auto mode
    analysisResult.value = null
    emit('update:bestMove', null)
    emit('update:ponderMove', null)
    emit('update:score', null)
  }
})

onMounted(() => {
  checkEngineStatus()
})

onUnmounted(() => {
  if (isAnalyzing.value) {
    stopAnalysis()
  }
})
</script>

<template>
  <div class="engine-panel">
    <div class="panel-header">
      <div class="header-title">引擎分析</div>
      <div class="header-actions">
        <el-tag 
          :type="isEngineAvailable ? 'success' : 'danger'" 
          size="small"
        >
          {{ isEngineAvailable ? 'ON' : 'OFF' }}
        </el-tag>
        <el-switch
          v-model="autoAnalyze"
          :disabled="!isEngineAvailable"
          active-text="自动"
          inactive-text="手动"
          size="small"
          class="auto-analyze-switch"
          @change="handleAutoAnalyzeChange"
        />
        <el-button 
          v-if="!autoAnalyze && !isAnalyzing"
          type="primary" 
          size="small"
          class="analyze-btn"
          :disabled="!isEngineAvailable"
          @click="startAnalysis"
        >
          <el-icon><VideoPlay /></el-icon>
        </el-button>
        <el-button 
          v-if="isAnalyzing"
          type="danger" 
          size="small"
          class="analyze-btn"
          @click="stopAnalysis"
        >
          <el-icon><VideoPause /></el-icon>
          停止
        </el-button>
      </div>
    </div>
    
    <div class="panel-settings">
      <el-form size="small" label-position="left" label-width="60px">
        <!-- Basic settings (always visible) -->
        <div class="settings-row">
          <el-form-item label="深度">
            <el-input-number 
              v-model="depth" 
              :min="10" 
              :max="40" 
              :step="5"
              controls-position="right"
              size="small"
            />
          </el-form-item>
        </div>
        <div class="settings-row">
          <el-form-item label="变着">
            <el-input-number 
              v-model="multiPv" 
              :min="1" 
              :max="5"
              controls-position="right"
              size="small"
            />
          </el-form-item>
        </div>
        
        <!-- Advanced settings toggle -->
        <div class="settings-toggle" @click="showAdvancedSettings = !showAdvancedSettings">
          <span class="toggle-text">高级设置</span>
          <el-icon :class="{ 'is-expanded': showAdvancedSettings }">
            <ArrowDown />
          </el-icon>
        </div>
        
        <!-- Advanced settings (collapsible) -->
        <el-collapse-transition>
          <div v-show="showAdvancedSettings" class="advanced-settings">
            <div class="settings-row">
              <el-form-item label="线程">
                <el-input-number 
                  v-model="threads" 
                  :min="1" 
                  :max="16"
                  controls-position="right"
                  size="small"
                />
              </el-form-item>
            </div>
            <div class="settings-row">
              <el-form-item label="哈希">
                <el-input-number 
                  v-model="hash" 
                  :min="128" 
                  :max="4096" 
                  :step="128"
                  controls-position="right"
                  size="small"
                />
              </el-form-item>
            </div>
            <div class="settings-row">
              <el-form-item label="胜率" title="显示每条变着的胜/和/负概率">
                <el-switch v-model="showWDL" size="small" />
              </el-form-item>
            </div>
          </div>
        </el-collapse-transition>
      </el-form>
    </div>
    
    <div class="panel-content">
      <div v-if="isAnalyzing" class="analyzing">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>正在分析...</span>
      </div>
      
      <div v-else-if="error" class="error">
        <el-icon><WarningFilled /></el-icon>
        <span>{{ error }}</span>
      </div>
      
      <div v-else-if="lines.length > 0" class="analysis-lines">
        <div 
          v-for="(line, index) in lines" 
          :key="index"
          class="analysis-line"
        >
          <div class="line-header">
            <span class="line-index">{{ index + 1 }}</span>
            <span class="score" :class="getScoreClass(line)">
              {{ formatScore(line) }}
            </span>
            <span class="depth">深度 {{ line.depth }}</span>
          </div>
          <div v-if="showWDL && hasWdl(line)" class="line-wdl">
            胜 {{ wdlPct(line.wdlWin) }}% 和 {{ wdlPct(line.wdlDraw) }}% 负 {{ wdlPct(line.wdlLoss) }}%
          </div>
          <div class="pv">{{ formatPv(line.pv) }}</div>
        </div>
        
        <div v-if="bestMove" class="best-move">
          <span class="label">最佳着法:</span>
          <span class="move">{{ bestMoveChinese }}</span>
          <span class="move-uci">({{ bestMove }})</span>
        </div>
      </div>
      
      <div v-else class="empty-hint">
        {{ autoAnalyze ? '等待棋局变化...' : '点击"分析"按钮或开启自动分析' }}
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.engine-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: var(--panel-bg);
  border-radius: 8px;
  overflow: hidden;
}

.panel-header {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 18px;
  background-color: var(--header-bg);
  border-bottom: 1px solid var(--border-color);
}

.header-title {
  font-weight: 600;
  font-size: 18px;
  color: var(--text-color);
}

.header-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;

  .auto-analyze-switch {
    margin-right: 0;
  }
}

.analyze-btn {
  padding: 5px 5px;
  font-size: 13px;

  :deep(.el-icon) {
    font-size: 14px;
  }
}

.panel-settings {
  padding: 12px 16px;
  border-bottom: 1px solid var(--border-color);
  
  .el-form {
    --el-form-label-font-size: 12px;
  }
  
  .el-form-item {
    margin-bottom: 0;
  }
  
  .el-form-item__label {
    color: var(--text-secondary);
    font-size: 12px;
    padding-right: 8px;
  }
  
  .el-input-number {
    width: 90px;
    
    :deep(.el-input__inner) {
      text-align: center;
    }
  }
  
  .settings-row {
    margin-bottom: 8px;
    
    &:last-child {
      margin-bottom: 0;
    }
    
    .el-form-item {
      display: flex;
      align-items: center;
      width: 100%;
      margin-bottom: 0;
    }
  }
  
  .settings-toggle {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 6px 0;
    cursor: pointer;
    color: var(--text-secondary);
    font-size: 12px;
    border-top: 1px solid var(--border-color);
    margin-top: 8px;
    transition: color 0.2s;
    
    &:hover {
      color: var(--primary-color);
    }
    
    .el-icon {
      transition: transform 0.3s;
      
      &.is-expanded {
        transform: rotate(180deg);
      }
    }
  }
  
  .advanced-settings {
    padding-top: 8px;
  }
}

.panel-content {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.analyzing {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--primary-color);
  padding: 20px;
  font-size: 16px;
  
  .is-loading {
    animation: rotating 1s linear infinite;
  }
}

.error {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--error-color);
  padding: 20px;
  text-align: center;
  justify-content: center;
  font-size: 16px;
}

.analysis-lines {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.analysis-line {
  background-color: var(--item-bg);
  border-radius: 6px;
  padding: 10px 12px;
}

.line-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.line-index {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--border-color);
  border-radius: 50%;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-color);
}

.score {
  font-weight: 600;
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Hiragino Sans GB', 'WenQuanYi Micro Hei', sans-serif;
  font-size: 16px;
  
  &.score-winning {
    color: #4CAF50;
  }
  
  &.score-losing {
    color: #F44336;
  }
  
  &.score-equal {
    color: var(--text-color);
  }
}

.depth {
  font-size: 14px;
  color: var(--text-color);
}

.line-wdl {
  font-size: 13px;
  color: var(--text-color);
  margin-bottom: 4px;
}

.pv {
  font-family: 'PingFang SC', 'Microsoft YaHei', 'Hiragino Sans GB', 'WenQuanYi Micro Hei', sans-serif;
  font-size: 16px;
  color: var(--text-color);
  word-break: break-all;
}

.best-move {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  
  .label {
    color: var(--text-color);
  }
  
  .move {
    font-weight: 600;
    color: var(--primary-color);
  }
  
  .move-uci {
    display:none;
    font-size: 12px;
    color: var(--text-color);
    font-family: 'PingFang SC', 'Microsoft YaHei', 'Hiragino Sans GB', 'WenQuanYi Micro Hei', sans-serif;
  }
}

.empty-hint {
  text-align: center;
  color: var(--text-secondary);
  padding: 20px;
  font-size: 16px;
}

@keyframes rotating {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>
