<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/themeStore'
import { Menu, User, Sunny, Moon, MostlyCloudy } from '@element-plus/icons-vue'

const emit = defineEmits<{
  'toggle-menu': []
}>()

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const themeStore = useThemeStore()

const isAuthenticated = computed(() => authStore.isAuthenticated)
const username = computed(() => authStore.user?.username || '')

function handleUserAction() {
  if (isAuthenticated.value) {
    // Show user menu or navigate to profile
    router.push('/library')
  } else {
    router.push('/login')
  }
}

function cycleTheme() {
  const themes = ['light', 'system', 'dark'] as const
  const currentIndex = themes.indexOf(themeStore.theme)
  const nextIndex = (currentIndex + 1) % themes.length
  themeStore.setTheme(themes[nextIndex])
}

const themeIcon = computed(() => {
  switch (themeStore.theme) {
    case 'light': return Sunny
    case 'dark': return Moon
    default: return MostlyCloudy
  }
})

const themeLabel = computed(() => {
  switch (themeStore.theme) {
    case 'light': return '浅色'
    case 'dark': return '深色'
    default: return '自动'
  }
})

const currentPageLabel = computed(() => {
  const name = route.name as string | undefined
  if (name === 'notation') return '打谱'
  if (name === 'study') return '记谱'
  if (name === 'library') return '谱库'
  return '象棋助手'
})
</script>

<template>
  <nav class="mobile-bottom-bar">
    <button class="bottom-bar-item" @click="emit('toggle-menu')">
      <el-icon :size="20"><Menu /></el-icon>
      <span class="item-label">菜单</span>
    </button>
    
    <div class="bottom-bar-item">
      <el-icon :size="20"><House /></el-icon>
      <span class="item-label">{{ currentPageLabel }}</span>
   </div>
    
    <button class="bottom-bar-item" @click="cycleTheme">
      <el-icon :size="20"><component :is="themeIcon" /></el-icon>
      <span class="item-label">{{ themeLabel }}</span>
    </button>
    
    <button class="bottom-bar-item" @click="handleUserAction">
      <el-avatar v-if="isAuthenticated" :size="24" class="user-avatar">
        {{ username[0]?.toUpperCase() }}
      </el-avatar>
      <el-icon v-else :size="20"><User /></el-icon>
      <span class="item-label">{{ isAuthenticated ? '我的' : '登录' }}</span>
    </button>
  </nav>
</template>

<style lang="scss" scoped>
.mobile-bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 0 8px;
  background: var(--panel-bg);
  border-top: 1px solid var(--border-color);
  z-index: 100;
  
  // Safe area for notched devices (iPhone X+)
  padding-bottom: env(safe-area-inset-bottom, 0px);
}

.bottom-bar-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  padding: 6px 12px;
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  border-radius: 8px;
  transition: all 0.2s;
  min-width: 56px;
  
  &:hover, &:active {
    color: var(--primary-color);
    background-color: var(--hover-bg);
  }
  
  .item-label {
    font-size: 10px;
    line-height: 1;
  }
}

.bottom-bar-logo {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  
  .logo-icon {
    font-size: 20px;
  }
  
  .logo-text {
    font-size: 10px;
    color: var(--text-color);
    font-weight: 500;
  }
}

.user-avatar {
  background-color: var(--primary-color);
  color: white;
  font-size: 12px;
}
</style>
