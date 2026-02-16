<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useGameStore } from '@/stores/game'
import { useEngineStore } from '@/stores/engine'
import { useSettingsStore } from '@/stores/settingsStore'
import { useLayoutStore } from '@/stores/layoutStore'
import { gameApi } from '@/api/game'
import { generateChineseNotation } from '@/utils/notation'
import { getGameStatus, type GameStatus } from '@/utils/xiangqiRules'
import ChessBoard from '@/components/ChessBoard.vue'
import MoveList from '@/components/MoveList.vue'
import CommentArea from '@/components/CommentArea.vue'
import BranchList from '@/components/BranchList.vue'
import ControlBar from '@/components/ControlBar.vue'
import EnginePanel from '@/components/EnginePanel.vue'
import ScoreChart from '@/components/ScoreChart.vue'
import GameStatusBanner from '@/components/GameStatusBanner.vue'
import type { Position, Move, PieceType } from '@/types'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, DocumentChecked, Reading } from '@element-plus/icons-vue'

const router = useRouter()
const gameStore = useGameStore()
const engineStore = useEngineStore()
const settingsStore = useSettingsStore()
const layoutStore = useLayoutStore()

// Use layout store for breakpoints and panel visibility
const isMobile = computed(() => layoutStore.isMobile)
const isTablet = computed(() => layoutStore.isTablet)
const isDesktop = computed(() => layoutStore.isDesktop)
// Grid column count based on visible panels (tablet and desktop, incl. iPad Pro 11" landscape)
const layoutCols = computed(() => {
  if (layoutStore.isMobile) return 1
  const showMove = layoutStore.moveSectionVisible
  const showInfo = layoutStore.infoSectionVisible && (layoutStore.isTablet || layoutStore.isDesktop)
  if (showMove && showInfo) return 3
  if (showMove || showInfo) return 2
  return 1
})

// Animated grid columns when not mobile: avoid jump by transitioning column widths (0 ↔ 280/300)
const panelColWidth = computed(() => (layoutStore.isLargeDesktop ? 300 : 280))
const notationGridStyle = computed(() => {
  if (layoutStore.isMobile) return {}
  const moveW = layoutStore.moveSectionVisible ? panelColWidth.value : 0
  const infoW = (layoutStore.isTablet || layoutStore.isDesktop) && layoutStore.infoSectionVisible ? panelColWidth.value : 0
  return { gridTemplateColumns: `1fr ${moveW}px ${infoW}px` }
})

// Mobile tabs
const activeMobileTab = ref('moves')

// Show page title only when board-toolbar has enough width (avoid overlap with buttons)
const boardToolbarRef = ref<HTMLElement | null>(null)
const boardToolbarWidth = ref(0)
// Only show title when toolbar is wide enough that it won't be covered by toggle icons
const TITLE_VISIBLE_MIN_TOOLBAR_WIDTH = 720
const showNotationTitle = computed(() => boardToolbarWidth.value >= TITLE_VISIBLE_MIN_TOOLBAR_WIDTH)

// Compact toolbar: icon-only buttons and hide "显示提示" when narrow, mobile, or tablet
const toolbarCompact = computed(
  () =>
    boardToolbarWidth.value < TITLE_VISIBLE_MIN_TOOLBAR_WIDTH || layoutStore.isMobile || layoutStore.isTablet
)

// When narrow, wrapped rows align left (toggle row on second line left-aligned)
const toolbarNarrow = computed(() => boardToolbarWidth.value > 0 && boardToolbarWidth.value < TITLE_VISIBLE_MIN_TOOLBAR_WIDTH)

const showSaveDialog = ref(false)
const saving = ref(false)
const gameForm = ref({
  title: '',
  redPlayer: '',
  blackPlayer: '',
  event: '',
  result: ''
})

// Engine analysis arrow state
const engineBestMove = ref<{ from: Position; to: Position } | null>(null)
const enginePonderMove = ref<{ from: Position; to: Position } | null>(null)
const showEngineArrows = ref(true)

// Game status tracking
const gameStatus = ref<GameStatus>('playing')

// Update game status whenever board position changes
watch(
  () => gameStore.currentPosition,
  (newPosition) => {
    if (newPosition && newPosition.pieces) {
      gameStatus.value = getGameStatus(newPosition.pieces, newPosition.currentSide)
    }
  },
  { deep: true, immediate: true }
)

const highlightedMove = computed(() => {
  const node = gameStore.currentNode
  if (node.move) {
    return { from: node.move.from, to: node.move.to }
  }
  return null
})

// Generate proper FEN for engine analysis
const currentFen = computed(() => {
  return generateFen(gameStore.currentPosition.pieces, gameStore.currentSide)
})

const notationTitleFull = computed(() => {
  const title = gameStore.gameInfo?.title || '新棋谱'
  return `打谱：${title}`
})

const notationTitleDisplay = computed(() => {
  const title = gameStore.gameInfo?.title || '新棋谱'
  const full = `打谱：${title}`
  if (title.length <= 6) return full
  return `打谱：${title.slice(0, 6)}...`
})

/**
 * Generate FEN string from board position
 */
function generateFen(pieces: (PieceType)[][], currentSide: 'red' | 'black'): string {
  const pieceToFen: Record<string, string> = {
    'r-king': 'K', 'r-advisor': 'A', 'r-elephant': 'B',
    'r-horse': 'N', 'r-rook': 'R', 'r-cannon': 'C', 'r-pawn': 'P',
    'b-king': 'k', 'b-advisor': 'a', 'b-elephant': 'b',
    'b-horse': 'n', 'b-rook': 'r', 'b-cannon': 'c', 'b-pawn': 'p'
  }
  
  const rows: string[] = []
  for (let y = 0; y < 10; y++) {
    let row = ''
    let emptyCount = 0
    for (let x = 0; x < 9; x++) {
      const piece = pieces[y][x]
      if (piece) {
        if (emptyCount > 0) {
          row += emptyCount
          emptyCount = 0
        }
        row += pieceToFen[piece] || '?'
      } else {
        emptyCount++
      }
    }
    if (emptyCount > 0) {
      row += emptyCount
    }
    rows.push(row)
  }
  
  const fenBoard = rows.join('/')
  const side = currentSide === 'red' ? 'w' : 'b'
  return `${fenBoard} ${side} - - 0 1`
}

// Handle engine analysis updates
function handleBestMoveUpdate(move: { from: Position; to: Position } | null) {
  engineBestMove.value = move
}

function handlePonderMoveUpdate(move: { from: Position; to: Position } | null) {
  enginePonderMove.value = move
}

function handleScoreUpdate(score: number | null) {
  if (score !== null) {
    const moveNumber = gameStore.currentMoveNumber
    const notation = gameStore.currentNode.move?.notation
    gameStore.addScore(moveNumber, score, notation)
  }
}

function handleChartSelectMove(moveNumber: number) {
  // Navigate to the specific move in the game tree
  // This requires finding the node at that move number
  const line = gameStore.currentLine
  if (moveNumber < line.length) {
    gameStore.goToNode(line[moveNumber].id)
  }
}

// Execute a move (used for both human and engine moves)
function executeMove(from: Position, to: Position) {
  const piece = gameStore.currentPosition.pieces[from.y][from.x]
  if (!piece) return
  
  const notation = generateChineseNotation(
    piece, 
    from, 
    to, 
    gameStore.currentPosition.pieces
  )
  
  const move: Move = {
    from,
    to,
    piece,
    notation,
    captured: gameStore.currentPosition.pieces[to.y][to.x] || undefined
  }
  
  gameStore.makeMove(move)
}

function handleMove(from: Position, to: Position) {
  // Don't allow human moves when it's the engine's turn and engine is thinking
  if (engineStore.isThinking) {
    return
  }
  
  // Check if this is the engine's turn (human shouldn't move for engine)
  const currentSide = gameStore.currentSide
  if (engineStore.shouldEnginePlay(currentSide)) {
    return
  }
  
  // Don't allow moves if game has ended
  if (gameStatus.value === 'checkmate' || gameStatus.value === 'stalemate') {
    return
  }
  
  executeMove(from, to)
}

function handleSelectMove(nodeId: string) {
  gameStore.goToNode(nodeId)
}

function handleCommentSave(comment: string) {
  gameStore.updateComment(comment)
}

function handleSelectBranch(nodeId: string) {
  gameStore.goToNode(nodeId)
}

function handleDeleteBranch(nodeId: string) {
  ElMessageBox.confirm('确定要删除这个分支吗？', '删除分支', {
    type: 'warning'
  }).then(() => {
    gameStore.moveTree.deleteNode(nodeId)
    ElMessage.success('分支已删除')
  }).catch(() => {})
}

/** Go to next move; if already at last move, hint the user. */
function handleNext() {
  const node = gameStore.currentNode
  if (node.children.length === 0) {
    ElMessage.info('已是最后一着')
    return
  }
  gameStore.goForward()
}

function handleKeyboard(e: KeyboardEvent) {
  switch (e.key) {
    case 'ArrowLeft':
      gameStore.goBack()
      break
    case 'ArrowRight':
      handleNext()
      break
    case 'Home':
      gameStore.goToStart()
      break
    case 'End':
      gameStore.goToEnd()
      break
  }
}

function handleNewGame() {
  if (gameStore.isDirty) {
    ElMessageBox.confirm('当前棋谱未保存，确定要新建吗？', '新建棋谱', {
      type: 'warning'
    }).then(() => {
      gameStore.newGame()
      engineStore.resetEngineMode()
    }).catch(() => {})
  } else {
    gameStore.newGame()
    engineStore.resetEngineMode()
  }
}

function openSaveDialog() {
  const info = gameStore.gameInfo
  gameForm.value = {
    ...info,
    event: info.event ?? '',
    result: info.result ?? ''
  }
  showSaveDialog.value = true
}

function goToStudy() {
  const gameId = gameStore.currentGameId
  if (gameId != null) {
    router.push({ name: 'study', query: { gameId: String(gameId) } })
  } else {
    router.push({ name: 'study' })
  }
}

async function saveGame() {
  saving.value = true
  try {
    const gameData = gameStore.toJSON()
    gameData.info = { ...gameForm.value, date: new Date().toISOString().split('T')[0] }
    
    const request = {
      title: gameForm.value.title || '新棋谱',
      redPlayer: gameForm.value.redPlayer,
      blackPlayer: gameForm.value.blackPlayer,
      event: gameForm.value.event,
      result: gameForm.value.result,
      gameData: JSON.stringify(gameData)
    }
    
    if (gameStore.currentGameId) {
      await gameApi.updateGame(gameStore.currentGameId, request)
      ElMessage.success('棋谱已更新')
    } else {
      const game = await gameApi.createGame(request)
      gameStore.currentGameId = game.id
      ElMessage.success('棋谱已保存')
    }
    
    gameStore.gameInfo = { ...gameData.info, result: gameData.info.result ?? '' }
    gameStore.isDirty = false
    showSaveDialog.value = false
  } catch (error: any) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// Engine auto-play logic
async function triggerEngineMove() {
  if (!engineStore.isEngineAvailable || engineStore.isThinking) {
    return
  }
  
  const currentSide = gameStore.currentSide
  if (!engineStore.shouldEnginePlay(currentSide)) {
    return
  }
  
  // Small delay for more natural feel
  await new Promise(resolve => setTimeout(resolve, 300))
  
  const result = await engineStore.getEngineMove(currentFen.value)
  if (result) {
    executeMove(result.from, result.to)
    
    // Add score to chart
    if (result.score !== null) {
      gameStore.addScore(gameStore.currentMoveNumber, result.score)
    }
  }
}

// Watch for side changes to trigger engine moves
watch(
  () => [gameStore.currentSide, engineStore.enginePlaysRed, engineStore.enginePlaysBlack],
  () => {
    triggerEngineMove()
  }
)

let toolbarResizeObserver: ResizeObserver | null = null
onMounted(() => {
  window.addEventListener('keydown', handleKeyboard)
  engineStore.checkEngineStatus()
  nextTick(() => {
    const toolbar = boardToolbarRef.value
    if (toolbar && typeof ResizeObserver !== 'undefined') {
      toolbarResizeObserver = new ResizeObserver(() => {
        boardToolbarWidth.value = toolbar.clientWidth
      })
      toolbarResizeObserver.observe(toolbar)
      boardToolbarWidth.value = toolbar.clientWidth
    }
  })
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyboard)
  if (toolbarResizeObserver && boardToolbarRef.value) {
    toolbarResizeObserver.unobserve(boardToolbarRef.value)
    toolbarResizeObserver = null
  }
  engineStore.stopThinking()
})
</script>

<template>
  <div class="notation-page" :class="{ 'is-mobile': isMobile, 'is-tablet': isTablet }">
    <!-- Game Status Banner -->
    <GameStatusBanner 
      :game-status="gameStatus" 
      :current-side="gameStore.currentSide" 
    />
    
    <div 
      class="notation-layout" 
      :class="[layoutCols === 1 ? 'layout-cols-1' : 'layout-cols-animated']"
      :style="notationGridStyle"
    >
      <!-- Board Section (includes toolbar) -->
      <div class="board-section">
        <!-- Toolbar moved inside board section -->
        <div ref="boardToolbarRef" class="board-toolbar" :class="{ 'toolbar-compact': toolbarCompact, 'toolbar-narrow': toolbarNarrow }">
          <div class="toolbar-left">
            <el-button type="primary" size="normal" @click="handleNewGame">
              <span class="btn-icon"><el-icon><Plus /></el-icon></span>
              <span class="btn-text">新建</span>
            </el-button>
            <el-button type="primary" size="normal" @click="openSaveDialog">
              <span class="btn-icon"><el-icon><DocumentChecked /></el-icon></span>
              <span class="btn-text">保存</span>
            </el-button>
            <el-button type="primary" size="normal" @click="goToStudy">
              <span class="btn-icon"><el-icon><Reading /></el-icon></span>
              <span class="btn-text">记谱</span>
            </el-button>
          </div>
          <el-tooltip
            v-if="showNotationTitle"
            :content="notationTitleFull"
            :disabled="(gameStore.gameInfo?.title || '新棋谱').length <= 6"
            placement="bottom"
          >
            <h1 class="notation-page-title">{{ notationTitleDisplay }}</h1>
          </el-tooltip>
          <div class="toolbar-right-wrap">
          <!-- Layout toggle buttons: sidebar, move-section, info-section -->
          <div class="layout-toggles">
            <button
              type="button"
              class="layout-toggle-btn"
              :class="{ active: layoutStore.sidebarVisible }"
              :title="layoutStore.sidebarVisible ? '隐藏侧边栏' : '显示侧边栏'"
              @click="layoutStore.toggleSidebar()"
            >
              <span class="layout-icon layout-icon-sidebar">
                <span class="layout-icon-bar" />
              </span>
            </button>
            <button
              v-if="!isMobile"
              type="button"
              class="layout-toggle-btn"
              :class="{ active: layoutStore.moveSectionVisible }"
              :title="layoutStore.moveSectionVisible ? '隐藏招法面板' : '显示招法面板'"
              @click="layoutStore.toggleMoveSection()"
            >
              <span class="layout-icon layout-icon-move">
                <span class="layout-icon-bar" />
              </span>
            </button>
            <button
              v-if="isTablet || isDesktop"
              type="button"
              class="layout-toggle-btn"
              :class="{ active: layoutStore.infoSectionVisible }"
              :title="layoutStore.infoSectionVisible ? '隐藏信息面板' : '显示信息面板'"
              @click="layoutStore.toggleInfoSection()"
            >
              <span class="layout-icon layout-icon-info">
                <span class="layout-icon-bar" />
              </span>
            </button>
          </div>
          
          <span class="toolbar-divider" aria-hidden="true" />
          
          <el-switch
            v-model="settingsStore.showLegalMoves"
            @change="settingsStore.saveSettings"
            :active-text="toolbarCompact ? '' : '显示提示'"
            :inactive-text="''"
            class="legal-moves-switch"
          />
          </div>
        </div>
        
        <div class="board-wrapper">
          <ChessBoard 
            :board-state="gameStore.currentPosition"
            :game-status="gameStatus"
            :highlighted-move="highlightedMove"
            :best-move="showEngineArrows ? engineBestMove : null"
            :ponder-move="showEngineArrows ? enginePonderMove : null"
            :show-arrows="showEngineArrows"
            @move="handleMove"
          />
        </div>
        
        <ControlBar 
          @first="gameStore.goToStart()"
          @prev="gameStore.goBack()"
          @next="handleNext"
          @last="gameStore.goToEnd()"
        />
      </div>
      
      <!-- Move Section (in DOM when !isMobile so grid column width can animate) -->
      <div
        v-if="!isMobile"
        v-show="layoutStore.moveSectionVisible"
        class="move-section move-section-panel"
      >
        <MoveList 
          :moves="gameStore.currentLine"
          :current-node-id="gameStore.currentNodeId"
          @select-move="handleSelectMove"
        />
        <EnginePanel 
          :fen="currentFen"
          :board="gameStore.currentPosition.pieces"
          :current-side="gameStore.currentSide"
          @update:best-move="handleBestMoveUpdate"
          @update:ponder-move="handlePonderMoveUpdate"
          @update:score="handleScoreUpdate"
        />
      </div>
      
      <!-- Info Section (in DOM when tablet/desktop so grid column width can animate) -->
      <div
        v-if="isTablet || isDesktop"
        v-show="layoutStore.infoSectionVisible"
        class="info-section info-section-panel"
      >
        <CommentArea 
          :comment="gameStore.currentNode.comment"
          @save="handleCommentSave"
        />
        <BranchList 
          :current-node="gameStore.currentNode"
          @select-branch="handleSelectBranch"
          @delete-branch="handleDeleteBranch"
        />
        <ScoreChart 
          :scores="gameStore.scoreHistory"
          :current-move-number="gameStore.currentMoveNumber"
          @select-move="handleChartSelectMove"
        />
      </div>
    </div>
    
    <!-- Mobile Tabs Section -->
    <div class="mobile-tabs-section" v-if="isMobile">
      <el-tabs v-model="activeMobileTab" class="mobile-tabs">
        <el-tab-pane label="招法" name="moves">
          <div class="mobile-moves-wrap">
            <MoveList 
              :moves="gameStore.currentLine"
              :current-node-id="gameStore.currentNodeId"
              @select-move="handleSelectMove"
            />
          </div>
        </el-tab-pane>
        <el-tab-pane label="引擎" name="engine">
          <div class="mobile-engine-wrap">
            <EnginePanel 
              :fen="currentFen"
              :board="gameStore.currentPosition.pieces"
              :current-side="gameStore.currentSide"
              @update:best-move="handleBestMoveUpdate"
              @update:ponder-move="handlePonderMoveUpdate"
              @update:score="handleScoreUpdate"
            />
          </div>
        </el-tab-pane>
        <el-tab-pane label="信息" name="info">
          <div class="mobile-info-content">
            <CommentArea 
              :comment="gameStore.currentNode.comment"
              @save="handleCommentSave"
            />
            <BranchList 
              :current-node="gameStore.currentNode"
              @select-branch="handleSelectBranch"
              @delete-branch="handleDeleteBranch"
            />
            <div class="mobile-score-chart-wrap">
              <ScoreChart 
                :scores="gameStore.scoreHistory"
                :current-move-number="gameStore.currentMoveNumber"
                @select-move="handleChartSelectMove"
              />
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
    
    <!-- Save Dialog -->
    <el-dialog v-model="showSaveDialog" title="保存棋谱" width="400px">
      <el-form :model="gameForm" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="gameForm.title" placeholder="请输入棋谱标题" />
        </el-form-item>
        <el-form-item label="红方">
          <el-input v-model="gameForm.redPlayer" placeholder="红方棋手" />
        </el-form-item>
        <el-form-item label="黑方">
          <el-input v-model="gameForm.blackPlayer" placeholder="黑方棋手" />
        </el-form-item>
        <el-form-item label="赛事">
          <el-input v-model="gameForm.event" placeholder="比赛名称" />
        </el-form-item>
        <el-form-item label="结果">
          <el-select v-model="gameForm.result" placeholder="比赛结果">
            <el-option label="红胜" value="red_win" />
            <el-option label="黑胜" value="black_win" />
            <el-option label="和棋" value="draw" />
            <el-option label="未知" value="unknown" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showSaveDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveGame">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.notation-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

// ============================================
// Notation Layout Grid
// ============================================
.notation-layout {
  flex: 1;
  display: grid;
  gap: 16px;
  min-height: 0;
  overflow: hidden;
  grid-template-rows: 1fr;

  &.layout-cols-1 {
    grid-template-columns: 1fr;
  }

  // Animated columns: transition avoids board jump when toggling move/info panels
  &.layout-cols-animated {
    transition: grid-template-columns 0.25s ease;
  }
}

// ============================================
// Board Section
// ============================================
.board-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  min-width: 0; /* allow grid to shrink below content (canvas 570px) on mobile */
  overflow: hidden;
}

.board-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 8px 0;
  min-height: 52px;
  flex-shrink: 0;
  width: 100%;
  box-sizing: border-box;
  overflow: visible;
  min-width: 0;

  .toolbar-left {
    flex: 0 1 auto;
    display: flex;
    justify-content: flex-start;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    min-width: 0;
  }

  .notation-page-title {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
    line-height: 1.4;
    color: var(--text-color);
    text-align: center;
    flex: 1 1 0;
    min-width: 0;
    padding: 0 12px;
    white-space: nowrap;
  }

  .toolbar-right-wrap {
    flex: 1 1 auto;
    display: flex;
    justify-content: flex-end;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    min-width: 0;
  }

  /* When narrow (e.g. 2 rows), align both rows left */
  &.toolbar-narrow {
    justify-content: flex-start;

    .toolbar-right-wrap {
      justify-content: flex-start;
    }
  }

  .layout-toggles {
    display: flex;
    align-items: center;
    gap: 4px;
  }
  
  .layout-toggle-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 28px;
    padding: 0;
    background: var(--item-bg);
    border: 1px solid var(--border-color);
    border-radius: 6px;
    cursor: pointer;
    transition: border-color 0.2s, background 0.2s;
    
    &:hover {
      background: var(--hover-bg);
      border-color: var(--border-light);
    }
    
    &.active {
      border-color: var(--primary-color);
      background: var(--primary-bg);
      
      .layout-icon-bar {
        opacity: 1;
      }
    }
    
    &:not(.active) .layout-icon-bar {
      opacity: 0.35;
    }
  }
  
  .layout-icon {
    display: block;
    width: 22px;
    height: 16px;
    position: relative;
    background: transparent;
  }
  
  .layout-icon-bar {
    position: absolute;
    background: var(--text-color);
    border-radius: 2px;
    transition: opacity 0.2s;
  }
  
  .layout-icon-sidebar .layout-icon-bar {
    left: 0;
    top: 0;
    width: 5px;
    height: 16px;
  }
  
  .layout-icon-move .layout-icon-bar {
    right: 30%;
    top: 0;
    width: 5px;
    height: 16px;
  }
  
  .layout-icon-info .layout-icon-bar {
    right: 0;
    top: 0;
    width: 5px;
    height: 16px;
  }
  
  .toolbar-divider {
    display: inline-block;
    width: 0;
    height: 20px;
    margin: 0 4px;
    border-left: 1px solid var(--border-color);
    flex-shrink: 0;
  }
  
  .btn-icon {
    display: none; /* wide: text only */
  }
  .btn-text {
    display: inline;
  }
}

/* Compact (narrow toolbar / mobile / tablet): icon only, no text */
.board-toolbar.toolbar-compact .btn-icon {
  display: inline-flex;
}
.board-toolbar.toolbar-compact .btn-text {
  display: none;
}

.board-wrapper {
  flex: 1;
  min-height: 0;
  min-width: 0; /* allow flex to constrain width so board scales inside viewport */
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

// ============================================
// Move Section
// ============================================
.move-section,
.move-section-panel,
.info-section,
.info-section-panel {
  min-width: 0; /* allow grid column to shrink to 0 when hidden */
}

.move-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  overflow: hidden;

  > * {
    flex: 1;
    min-height: 0;
    max-height: 50%;
    overflow: hidden;
  }
}

// ============================================
// Info Section
// ============================================
.info-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  overflow: hidden;

  > * {
    flex: 1;
    min-height: 0;
    overflow: hidden;
  }
}

// ============================================
// Mobile Tabs Section
// ============================================
.mobile-tabs-section {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  
  .mobile-tabs {
    height: 100%;
    display: flex;
    flex-direction: column;
    
    :deep(.el-tabs__header) {
      margin-bottom: 8px;
      flex-shrink: 0;
    }
    
    :deep(.el-tabs__content) {
      flex: 1;
      overflow: hidden;
      
      .el-tab-pane {
        height: 100%;
        overflow-y: auto;
      }
    }
  }

  .mobile-moves-wrap {
    padding-bottom: calc(56px + env(safe-area-inset-bottom, 0px)); /* space between move list and mobile bottom bar */
    
    :deep(.move-list) {
      margin-bottom: 16px; /* additional visual spacing */
    }
  }

  .mobile-engine-wrap {
    padding-bottom: calc(56px + env(safe-area-inset-bottom, 0px)); /* space between engine panel and mobile bottom bar */
    
    :deep(.engine-panel) {
      margin-bottom: 16px; /* additional visual spacing */
    }
  }
  
  .mobile-info-content {
    display: flex;
    flex-direction: column;
    gap: 12px;

    > * {
      flex-shrink: 0;
    }

    .mobile-score-chart-wrap {
      min-height: 320px;
      flex-shrink: 0;
      padding-bottom: calc(76px + env(safe-area-inset-bottom, 0px)); /* space for mobile bottom bar */
    }
  }
}

// ============================================
// Mobile Layout Adjustments (allow full-page vertical scroll)
// ============================================
.is-mobile {
  height: auto;
  min-height: 100%;
  overflow: visible;

  .notation-layout {
    flex: 0 0 auto;
    overflow: visible;
  }

  .board-section {
    flex: 0 0 auto;
    overflow: visible;
  }

  .board-wrapper {
    flex: 0 0 auto;
    max-height: 50vh;
  }

  .mobile-tabs-section {
    flex: 0 0 auto;
    min-height: 0;
    overflow: visible;

    .mobile-tabs {
      height: auto;
    }

    :deep(.el-tabs__content) {
      overflow: visible;
    }

    :deep(.el-tab-pane) {
      height: auto;
      overflow: visible;
    }
  }
}

// ============================================
// Legal Moves Switch
// ============================================
.legal-moves-switch {
  --el-switch-on-color: var(--primary-color);
}
</style>
