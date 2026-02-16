<script setup lang="ts">
import { computed, ref, watch, onUnmounted } from 'vue'
import type { Side } from '@/types'
import type { GameStatus } from '@/utils/xiangqiRules'
import { getWinner } from '@/utils/xiangqiRules'
import { soundManager } from '@/utils/sounds'

const AUTO_HIDE_MS = 2000

interface Props {
  gameStatus: GameStatus
  currentSide: Side
}

const props = defineProps<Props>()

const bannerVisible = ref(false)
let hideTimer: ReturnType<typeof setTimeout> | null = null

function clearHideTimer() {
  if (hideTimer != null) {
    clearTimeout(hideTimer)
    hideTimer = null
  }
}

const winner = computed(() => getWinner(props.gameStatus, props.currentSide))

const statusMessage = computed(() => {
  /*
  if (props.gameStatus === 'check') {
    return {
      type: 'warning',
      title: '将军！',
      message: `${props.currentSide === 'red' ? '红方' : '黑方'}被将军`
    }
  }
  */
  
  if (props.gameStatus === 'checkmate') {
    const winnerSide = winner.value === 'red' ? '红方' : '黑方'
    return {
      type: 'success',
      title: '将死！',
      message: `${winnerSide}获胜！`
    }
  }
  
  if (props.gameStatus === 'stalemate') {
    return {
      type: 'info',
      title: '和棋',
      message: '无子可动 - 和局'
    }
  }
  
  return null
})

watch(
  () => props.gameStatus,
  (status, previousStatus) => {
    clearHideTimer()
    // Only play status sounds when transitioning to that status (e.g. after a move), not on initial load or when navigating the move tree
    if (previousStatus !== undefined) {
      if (status === 'check' && previousStatus !== 'check') {
        soundManager.playCheck()
      }
      if (status === 'checkmate' && previousStatus !== 'checkmate') {
        soundManager.playCheckmate()
        soundManager.playWin()
      }
    }
    if (status === 'checkmate' || status === 'stalemate') {
      bannerVisible.value = true
      hideTimer = setTimeout(() => {
        bannerVisible.value = false
        hideTimer = null
      }, AUTO_HIDE_MS)
    } else {
      bannerVisible.value = false
    }
  },
  { immediate: true }
)

onUnmounted(clearHideTimer)
</script>

<template>
  <transition name="fade">
    <div v-if="bannerVisible && statusMessage" :class="['game-status-banner', statusMessage.type]">
      <div class="status-content">
        <div class="status-icon">
          <span v-if="statusMessage.type === 'warning'">⚠️</span>
          <span v-else-if="statusMessage.type === 'success'">🎉</span>
          <span v-else>🤝</span>
        </div>
        <div class="status-text">
          <div class="status-title">{{ statusMessage.title }}</div>
          <div class="status-message">{{ statusMessage.message }}</div>
        </div>
      </div>
    </div>
  </transition>
</template>

<style lang="scss" scoped>
.game-status-banner {
  position: fixed;
  top: 80px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 1000;
  padding: 16px 32px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  backdrop-filter: blur(10px);
  min-width: 300px;
  
  &.warning {
    background: linear-gradient(135deg, rgba(255, 152, 0, 0.95), rgba(255, 193, 7, 0.95));
    border: 2px solid #ff9800;
  }
  
  &.success {
    background: linear-gradient(135deg, rgba(76, 175, 80, 0.95), rgba(129, 199, 132, 0.95));
    border: 2px solid #4caf50;
  }
  
  &.info {
    background: linear-gradient(135deg, rgba(33, 150, 243, 0.95), rgba(100, 181, 246, 0.95));
    border: 2px solid #2196f3;
  }
}

.status-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.status-icon {
  font-size: 32px;
  line-height: 1;
}

.status-text {
  flex: 1;
}

.status-title {
  font-size: 20px;
  font-weight: bold;
  color: white;
  margin-bottom: 4px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.status-message {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.95);
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
}

.fade-enter-active,
.fade-leave-active {
  transition: all 0.3s ease;
}

.fade-enter-from {
  opacity: 0;
  transform: translateX(-50%) translateY(-20px);
}

.fade-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-20px);
}
</style>
