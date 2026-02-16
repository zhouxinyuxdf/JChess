<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useGameStore } from '@/stores/game'
import { useLayoutStore } from '@/stores/layoutStore'
import { gameApi } from '@/api/game'
import { getGameStatus, type GameStatus } from '@/utils/xiangqiRules'
import type { Position } from '@/types'
import ChessBoard from '@/components/ChessBoard.vue'
import MoveList from '@/components/MoveList.vue'
import CommentArea from '@/components/CommentArea.vue'
import BranchList from '@/components/BranchList.vue'
import StudyControlBar from '@/components/StudyControlBar.vue'
import GameStatusBanner from '@/components/GameStatusBanner.vue'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const gameStore = useGameStore()
const layoutStore = useLayoutStore()

const isMobile = computed(() => layoutStore.isMobile)
const isTablet = computed(() => layoutStore.isTablet)
const isDesktop = computed(() => layoutStore.isDesktop)

// Show page title only when study-toolbar has enough width (avoid overlap with buttons)
const studyToolbarRef = ref<HTMLElement | null>(null)
const studyToolbarWidth = ref(0)
// Only show title when toolbar is wide enough that it won't be covered by toggle icons
const TITLE_VISIBLE_MIN_TOOLBAR_WIDTH = 720
const showStudyTitle = computed(() => studyToolbarWidth.value >= TITLE_VISIBLE_MIN_TOOLBAR_WIDTH)

const studyToolbarNarrow = computed(
  () => studyToolbarWidth.value > 0 && studyToolbarWidth.value < TITLE_VISIBLE_MIN_TOOLBAR_WIDTH
)

const layoutCols = computed(() => {
  if (layoutStore.isMobile) return 1
  const showMove = layoutStore.moveSectionVisible
  const showInfo = layoutStore.infoSectionVisible && (layoutStore.isTablet || layoutStore.isDesktop)
  if (showMove && showInfo) return 3
  if (showMove || showInfo) return 2
  return 1
})

const studyPanelColWidth = computed(() => (layoutStore.isLargeDesktop ? 300 : 280))
const studyGridStyle = computed(() => {
  if (layoutStore.isMobile) return {}
  const moveW = layoutStore.moveSectionVisible ? studyPanelColWidth.value : 0
  const infoW = (layoutStore.isTablet || layoutStore.isDesktop) && layoutStore.infoSectionVisible ? studyPanelColWidth.value : 0
  return { gridTemplateColumns: `1fr ${moveW}px ${infoW}px` }
})

const activeMobileTab = ref('moves')

const loading = ref(false)
const loadError = ref<string | null>(null)
const redRobot = ref(false)
const blackRobot = ref(false)
const guessMode = ref(false)
/** When user guessed wrong, show this as correct-move arrow briefly */
/** When guess is wrong: all correct moves with order (1, 2, 3...) for hint arrows. */
const correctMovesToReveal = ref<Array<{ from: Position; to: Position; order: number }> | null>(null)
const autoPlayTimer = ref<ReturnType<typeof setInterval> | null>(null)
const singleStepTimer = ref<ReturnType<typeof setTimeout> | null>(null)

const AUTO_PLAY_INTERVAL_MS = 2000
const SINGLE_ROBOT_DELAY_MS = 500
const STUDY_PROGRESS_KEY_PREFIX = 'studyProgress_'

const gameStatus = ref<GameStatus>('playing')

watch(
  () => gameStore.currentPosition,
  (newPosition) => {
    if (newPosition?.pieces) {
      gameStatus.value = getGameStatus(newPosition.pieces, newPosition.currentSide)
    }
  },
  { deep: true, immediate: true }
)

const highlightedMove = computed(() => {
  const node = gameStore.currentNode
  if (node?.move) {
    return { from: node.move.from, to: node.move.to }
  }
  return null
})

const hasGameLoaded = computed(() => {
  const line = gameStore.currentLine
  const root = gameStore.moveTree.getRootNode()
  return line.length > 1 || (root && root.children.length > 0)
})

const studyTitle = computed(() => {
  const title = gameStore.gameInfo?.title || '棋谱'
  return `记谱：${title}`
})

const isRobotTurn = computed(() => {
  const side = gameStore.currentSide
  return (redRobot.value && side === 'red') || (blackRobot.value && side === 'black')
})

/** On board move: in guess mode validate against next move(s); at last move always show hint. */
function handleBoardMove(from: Position, to: Position) {
  const node = gameStore.currentNode
  if (node.children.length === 0) {
    ElMessage.info('已是最后一着')
    return
  }
  if (!guessMode.value) return
  if (isRobotTurn.value) return
  const children = node.children
  const matchingIndex = children.findIndex(
    (child) =>
      child.move &&
      child.move.from.x === from.x &&
      child.move.from.y === from.y &&
      child.move.to.x === to.x &&
      child.move.to.y === to.y
  )
  if (matchingIndex >= 0) {
    clearAutoPlay()
    gameStore.goForward(matchingIndex)
    correctMovesToReveal.value = null
    ElMessage.success('正确')
  } else {
    correctMovesToReveal.value = children
      .filter((c) => c.move)
      .map((c, i) => ({
        from: c.move!.from,
        to: c.move!.to,
        order: i + 1
      }))
    if (correctMovesToReveal.value.length === 0) correctMovesToReveal.value = null
    const branchCount = children.length
    const wrongMsg =
      branchCount > 1
        ? `再想想（此处有 ${branchCount} 个变着，可任选其一）`
        : '再想想'
    ElMessage.error(wrongMsg)
    setTimeout(() => {
      correctMovesToReveal.value = null
    }, 2000)
  }
}

function clearAutoPlay() {
  if (autoPlayTimer.value) {
    clearInterval(autoPlayTimer.value)
    autoPlayTimer.value = null
  }
  if (singleStepTimer.value) {
    clearTimeout(singleStepTimer.value)
    singleStepTimer.value = null
  }
}

function scheduleRobotMove() {
  const node = gameStore.currentNode
  const side = gameStore.currentSide
  const hasNext = node.children.length > 0

  if (!hasNext) {
    clearAutoPlay()
    return
  }

  const redShouldPlay = redRobot.value && side === 'red'
  const blackShouldPlay = blackRobot.value && side === 'black'

  if (redShouldPlay || blackShouldPlay) {
    singleStepTimer.value = setTimeout(() => {
      singleStepTimer.value = null
      gameStore.goForward(0)
    }, SINGLE_ROBOT_DELAY_MS)
    return
  }

  if (redRobot.value && blackRobot.value && hasNext) {
    if (autoPlayTimer.value) return
    autoPlayTimer.value = setInterval(() => {
      const curr = gameStore.currentNode
      if (curr.children.length === 0) {
        clearAutoPlay()
        return
      }
      gameStore.goForward(0)
    }, AUTO_PLAY_INTERVAL_MS)
  }
}

watch(
  () => [gameStore.currentNodeId, redRobot.value, blackRobot.value],
  () => {
    clearAutoPlay()
    scheduleRobotMove()
  },
  { immediate: true }
)

function saveStudyProgress() {
  const gameId = gameStore.currentGameId
  if (gameId != null) {
    localStorage.setItem(
      STUDY_PROGRESS_KEY_PREFIX + gameId,
      gameStore.currentNodeId
    )
  }
}

watch(
  () => [gameStore.currentNodeId, gameStore.currentGameId],
  () => {
    saveStudyProgress()
  },
  { flush: 'post' }
)

onUnmounted(() => {
  clearAutoPlay()
  saveStudyProgress()
})

async function loadGameIfNeeded() {
  const gameId = route.query.gameId
  if (typeof gameId !== 'string' || !gameId) {
    return
  }
  const id = parseInt(gameId, 10)
  if (Number.isNaN(id)) return

  loading.value = true
  loadError.value = null
  try {
    const fullGame = await gameApi.getGame(id)
    const gameData = JSON.parse(fullGame.gameData ?? '{}') as import('@/types').GameData
    gameStore.loadGame(gameData, fullGame.id)
    const savedNodeId = localStorage.getItem(STUDY_PROGRESS_KEY_PREFIX + id)
    if (savedNodeId) {
      gameStore.goToNode(savedNodeId)
    }
  } catch (e: any) {
    loadError.value = e?.message || '加载棋谱失败'
    ElMessage.error(loadError.value || '加载棋谱失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadGameIfNeeded()
})

watch(
  () => route.query.gameId,
  (newId) => {
    if (newId) loadGameIfNeeded()
  }
)

function handleSelectMove(nodeId: string) {
  clearAutoPlay()
  gameStore.goToNode(nodeId)
}

function handleCommentSave(comment: string) {
  gameStore.updateComment(comment)
}

function handleSelectBranch(nodeId: string) {
  clearAutoPlay()
  gameStore.goToNode(nodeId)
}

function handleKeyboard(e: KeyboardEvent) {
  switch (e.key) {
    case 'ArrowLeft':
      clearAutoPlay()
      gameStore.goBack()
      break
    case 'ArrowRight':
      clearAutoPlay()
      handleNext()
      break
    case 'Home':
      clearAutoPlay()
      gameStore.goToStart()
      break
    case 'End':
      clearAutoPlay()
      gameStore.goToEnd()
      break
  }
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

function goToNotation() {
  router.push({ name: 'notation' })
}

function goToLibrary() {
  router.push({ name: 'library', query: { openIn: 'study' } })
}

let studyToolbarResizeObserver: ResizeObserver | null = null
onMounted(() => {
  window.addEventListener('keydown', handleKeyboard)
  nextTick(() => {
    const toolbar = studyToolbarRef.value
    if (toolbar && typeof ResizeObserver !== 'undefined') {
      studyToolbarResizeObserver = new ResizeObserver(() => {
        studyToolbarWidth.value = toolbar.clientWidth
      })
      studyToolbarResizeObserver.observe(toolbar)
      studyToolbarWidth.value = toolbar.clientWidth
    }
  })
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyboard)
  if (studyToolbarResizeObserver && studyToolbarRef.value) {
    studyToolbarResizeObserver.unobserve(studyToolbarRef.value)
    studyToolbarResizeObserver = null
  }
})
</script>

<template>
  <div class="study-page" :class="{ 'is-mobile': isMobile, 'is-tablet': isTablet }">
    <GameStatusBanner
      :game-status="gameStatus"
      :current-side="gameStore.currentSide"
    />

    <!-- Empty state: no game loaded -->
    <div v-if="!loading && !loadError && !hasGameLoaded" class="study-empty">
      <p class="empty-title">记谱</p>
      <p class="empty-hint">请从棋谱库选择一本棋谱进入记谱模式</p>
      <el-button type="primary" @click="goToLibrary">前往谱库</el-button>
    </div>

    <!-- Load error -->
    <div v-else-if="loadError" class="study-empty">
      <p class="empty-title">加载失败</p>
      <p class="empty-hint">{{ loadError }}</p>
      <el-button type="primary" @click="goToLibrary">返回谱库</el-button>
    </div>

    <!-- Study layout when game is loaded -->
    <template v-else>
      <div
        class="notation-layout"
        :class="[layoutCols === 1 ? 'layout-cols-1' : 'layout-cols-animated']"
        :style="studyGridStyle"
      >
        <div class="board-section">
          <div ref="studyToolbarRef" v-loading="loading" class="study-toolbar" :class="{ 'toolbar-narrow': studyToolbarNarrow }">
            <div class="study-toolbar-left">
              <div class="study-actions">
                <el-button type="primary" @click="goToNotation">返回打谱</el-button>
                <el-button type="primary" @click="goToLibrary">返回谱库</el-button>
              </div>
            </div>
            <h1 v-if="showStudyTitle" class="study-page-title">{{ studyTitle }}</h1>
            <div class="study-toolbar-right-wrap">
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
            <div class="study-toolbar-right">
              <el-tooltip content="开启后需在棋盘上走出下一步，走对则前进" placement="bottom">
                <el-switch
                  v-model="guessMode"
                  active-text="猜下一步"
                  class="guess-mode-switch"
                />
              </el-tooltip>
            </div>
            </div>
          </div>
          <div class="board-wrapper">
            <ChessBoard
              :board-state="gameStore.currentPosition"
              :game-status="gameStatus"
              :highlighted-move="highlightedMove"
              :best-move="null"
              :hint-moves="guessMode && correctMovesToReveal?.length ? correctMovesToReveal : null"
              :ponder-move="null"
              :show-arrows="guessMode || (correctMovesToReveal?.length ?? 0) > 0"
              @move="handleBoardMove"
            />
          </div>
          <StudyControlBar
            :red-robot="redRobot"
            :black-robot="blackRobot"
            :current-side="gameStore.currentSide"
            @first="gameStore.goToStart()"
            @prev="gameStore.goBack()"
            @next="handleNext"
            @last="gameStore.goToEnd()"
            @flip="() => {}"
            @update:red-robot="redRobot = $event"
            @update:black-robot="blackRobot = $event"
          />
        </div>

        <div
          v-if="!isMobile"
          v-show="layoutStore.moveSectionVisible"
          class="move-section"
        >
          <MoveList
            :moves="gameStore.currentLine"
            :current-node-id="gameStore.currentNodeId"
            :mask-future-moves="guessMode"
            @select-move="handleSelectMove"
          />
        </div>

        <div
          v-if="isTablet || isDesktop"
          v-show="layoutStore.infoSectionVisible"
          class="info-section"
        >
          <CommentArea
            :comment="gameStore.currentNode.comment"
            @save="handleCommentSave"
          />
          <BranchList
            :current-node="gameStore.currentNode"
            :read-only="true"
            @select-branch="handleSelectBranch"
            @delete-branch="() => {}"
          />
        </div>
      </div>

      <!-- Mobile tabs -->
      <div v-if="isMobile" class="mobile-tabs-section">
        <el-tabs v-model="activeMobileTab" class="mobile-tabs">
          <el-tab-pane label="招法" name="moves">
            <MoveList
              :moves="gameStore.currentLine"
              :current-node-id="gameStore.currentNodeId"
              :mask-future-moves="guessMode"
              @select-move="handleSelectMove"
            />
          </el-tab-pane>
          <el-tab-pane label="信息" name="info">
            <div class="mobile-info-content">
              <CommentArea
                :comment="gameStore.currentNode.comment"
                @save="handleCommentSave"
              />
              <BranchList
                :current-node="gameStore.currentNode"
                :read-only="true"
                @select-branch="handleSelectBranch"
                @delete-branch="() => {}"
              />
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>
  </div>
</template>

<style lang="scss" scoped>
.study-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

.study-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 24px;

  .empty-title {
    font-size: 20px;
    font-weight: 600;
    color: var(--text-color);
  }

  .empty-hint {
    color: var(--text-secondary);
    font-size: 14px;
  }
}

.study-toolbar {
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

  .study-toolbar-left {
    flex: 0 1 auto;
    display: flex;
    justify-content: flex-start;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    min-width: 0;
  }

  .study-toolbar-right-wrap {
    flex: 1 1 auto;
    display: flex;
    justify-content: flex-end;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    min-width: 0;
  }

  &.toolbar-narrow {
    justify-content: flex-start;

    .study-toolbar-right-wrap {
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
}

.study-page-title {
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

.study-toolbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.guess-mode-switch {
  --el-switch-on-color: var(--primary-color);
}

.study-actions {
  display: flex;
  gap: 8px;
}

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

  &.layout-cols-animated {
    transition: grid-template-columns 0.25s ease;
  }
}

.board-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  overflow: hidden;
}

.board-wrapper {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.move-section {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  overflow: hidden;

  /* No engine panel in study mode, so move list uses full column height */
  > * {
    flex: 1;
    min-height: 0;
    overflow: hidden;
  }
}

.info-section {
  min-width: 0;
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

  .mobile-info-content {
    display: flex;
    flex-direction: column;
    gap: 12px;

    > * {
      flex-shrink: 0;
    }
  }
}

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
</style>
