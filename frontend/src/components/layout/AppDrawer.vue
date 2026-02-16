<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/themeStore'
import { useSkinStore } from '@/stores/skinStore'
import { 
  Edit, FolderOpened, Reading, Plus, Close, 
  Sunny, Moon, MostlyCloudy, SwitchButton 
} from '@element-plus/icons-vue'

interface Props {
  visible: boolean
  mode: 'fixed' | 'overlay'
}

const props = defineProps<Props>()

const emit = defineEmits<{
  close: []
}>()

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const themeStore = useThemeStore()
const skinStore = useSkinStore()

const isAuthenticated = computed(() => authStore.isAuthenticated)
const username = computed(() => authStore.user?.username || '')

function navigateTo(path: string) {
  router.push(path)
  // Only close sidebar in overlay mode
  if (props.mode === 'overlay') {
    emit('close')
  }
}

function isActive(path: string): boolean {
  return route.path === path
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}

function handleLogin() {
  router.push('/login')
  if (props.mode === 'overlay') {
    emit('close')
  }
}
</script>

<template>
  <!-- Fixed sidebar for desktop -->
  <aside 
    v-if="mode === 'fixed'" 
    class="app-sidebar fixed-sidebar"
    :class="{ visible: visible }"
  >
    <div class="sidebar-content">
      <!-- Logo Section -->
      <div class="sidebar-logo" @click="navigateTo('/')">
        <span class="logo-icon"></span>
        <div class="logo-title-row">
          <span class="logo-text">象棋打谱</span>
          <span class="logo-credit">Built by Zhou Xinyu</span>
        </div>
      </div>
      
      <!-- Navigation Section -->
      <div class="sidebar-section">
        <div class="section-title">导航</div>
        <div 
          class="sidebar-item" 
          :class="{ active: isActive('/') }"
          @click="navigateTo('/')"
        >
          <el-icon><Edit /></el-icon>
          <span>打谱</span>
        </div>
        <div 
          class="sidebar-item"
          :class="{ active: isActive('/study') }"
          @click="navigateTo('/study')"
        >
          <el-icon><Reading /></el-icon>
          <span>记谱</span>
        </div>
        <div 
          class="sidebar-item"
          :class="{ active: isActive('/library') }"
          @click="navigateTo('/library')"
        >
          <el-icon><FolderOpened /></el-icon>
          <span>谱库</span>
        </div>
      </div>
      
      <!-- Quick Actions Section -->
      <div class="sidebar-section">
        <div class="section-title">快捷操作</div>
        <div class="sidebar-item" @click="navigateTo('/')">
          <el-icon><Plus /></el-icon>
          <span>新建棋谱</span>
        </div>
      </div>
      
      <!-- Recent Files Section (hidden) -->
      <div class="sidebar-section recent-files-section">
        <div class="section-title">最近打开</div>
        <div class="empty-hint">暂无最近打开的棋谱</div>
      </div>
      
      <!-- Spacer -->
      <div class="sidebar-spacer"></div>
      
      <!-- Skin Selector Section -->
      <div class="sidebar-section skin-section">
        <div class="section-title">外观设置</div>
        <div class="skin-row">
          <span class="skin-label">棋盘</span>
          <el-select 
            :model-value="skinStore.boardSkinId" 
            @update:model-value="skinStore.setBoardSkin"
            size="small"
            class="skin-select"
          >
            <el-option 
              v-for="skin in skinStore.boardSkins" 
              :key="skin.id"
              :label="skin.name"
              :value="skin.id"
            >
              <div class="skin-option">
                <span class="skin-preview" :style="{ background: skin.boardBg }"></span>
                <span>{{ skin.name }}</span>
              </div>
            </el-option>
          </el-select>
        </div>
        <div class="skin-row">
          <span class="skin-label">棋子</span>
          <el-select 
            :model-value="skinStore.pieceSkinId" 
            @update:model-value="skinStore.setPieceSkin"
            size="small"
            class="skin-select"
          >
            <el-option 
              v-for="skin in skinStore.pieceSkins" 
              :key="skin.id"
              :label="skin.name"
              :value="skin.id"
            >
              <div class="skin-option">
                <span class="piece-preview" :style="{ color: skin.redColor }">帅</span>
                <span class="piece-preview" :style="{ color: skin.blackColor }">将</span>
                <span>{{ skin.name }}</span>
              </div>
            </el-option>
          </el-select>
        </div>
      </div>
      
      <!-- Theme Toggle Section -->
      <div class="sidebar-section theme-section">
        <div class="section-title">主题</div>
        <div class="theme-toggle">
          <button 
            class="theme-btn"
            :class="{ active: themeStore.theme === 'light' }"
            @click="themeStore.setTheme('light')"
            title="浅色模式"
          >
            <el-icon><Sunny /></el-icon>
          </button>
          <button 
            class="theme-btn"
            :class="{ active: themeStore.theme === 'system' }"
            @click="themeStore.setTheme('system')"
            title="跟随系统"
          >
            <el-icon><MostlyCloudy /></el-icon>
          </button>
          <button 
            class="theme-btn"
            :class="{ active: themeStore.theme === 'dark' }"
            @click="themeStore.setTheme('dark')"
            title="深色模式"
          >
            <el-icon><Moon /></el-icon>
          </button>
        </div>
      </div>
      
      <!-- User Section -->
      <div class="sidebar-section user-section">
        <template v-if="isAuthenticated">
          <div class="user-info">
            <el-avatar :size="36" class="user-avatar">
              {{ username[0]?.toUpperCase() }}
            </el-avatar>
            <span class="username">{{ username }}</span>
          </div>
          <button class="logout-btn" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>
            <span>退出登录</span>
          </button>
        </template>
        <template v-else>
          <button class="login-btn" @click="handleLogin">
            登录 / 注册
          </button>
        </template>
      </div>
    </div>
  </aside>
  
  <!-- Overlay drawer for mobile/tablet -->
  <el-drawer
    v-else
    :model-value="visible"
    direction="ltr"
    :size="280"
    :with-header="false"
    :show-close="false"
    class="app-drawer-overlay"
    @close="emit('close')"
  >
    <div class="sidebar-content">
      <!-- Logo Section with close button -->
      <div class="sidebar-header">
        <div class="sidebar-logo" @click="navigateTo('/')">
          <span class="logo-icon"></span>
          <div class="logo-title-row">
            <span class="logo-text">象棋打谱</span>
            <span class="logo-credit">Built by Zhou Xinyu</span>
          </div>
        </div>
        <button class="close-btn" @click="emit('close')">
          <el-icon :size="20"><Close /></el-icon>
        </button>
      </div>
      
      <!-- Navigation Section -->
      <div class="sidebar-section">
        <div class="section-title">导航</div>
        <div 
          class="sidebar-item" 
          :class="{ active: isActive('/') }"
          @click="navigateTo('/')"
        >
          <el-icon><Edit /></el-icon>
          <span>打谱</span>
        </div>
        <div 
          class="sidebar-item"
          :class="{ active: isActive('/study') }"
          @click="navigateTo('/study')"
        >
          <el-icon><Reading /></el-icon>
          <span>记谱</span>
        </div>
        <div 
          class="sidebar-item"
          :class="{ active: isActive('/library') }"
          @click="navigateTo('/library')"
        >
          <el-icon><FolderOpened /></el-icon>
          <span>谱库</span>
        </div>

      </div>
      
      <!-- Quick Actions Section -->
      <div class="sidebar-section">
        <div class="section-title">快捷操作</div>
        <div class="sidebar-item" @click="navigateTo('/')">
          <el-icon><Plus /></el-icon>
          <span>新建棋谱</span>
        </div>
      </div>
      
      <!-- Recent Files Section (hidden) -->
      <div class="sidebar-section recent-files-section">
        <div class="section-title">最近打开</div>
        <div class="empty-hint">暂无最近打开的棋谱</div>
      </div>
      
      <!-- Spacer -->
      <div class="sidebar-spacer"></div>
      
      <!-- Skin Selector Section -->
      <div class="sidebar-section skin-section">
        <div class="section-title">外观设置</div>
        <div class="skin-row">
          <span class="skin-label">棋盘</span>
          <el-select 
            :model-value="skinStore.boardSkinId" 
            @update:model-value="skinStore.setBoardSkin"
            size="small"
            class="skin-select"
          >
            <el-option 
              v-for="skin in skinStore.boardSkins" 
              :key="skin.id"
              :label="skin.name"
              :value="skin.id"
            >
              <div class="skin-option">
                <span class="skin-preview" :style="{ background: skin.boardBg }"></span>
                <span>{{ skin.name }}</span>
              </div>
            </el-option>
          </el-select>
        </div>
        <div class="skin-row">
          <span class="skin-label">棋子</span>
          <el-select 
            :model-value="skinStore.pieceSkinId" 
            @update:model-value="skinStore.setPieceSkin"
            size="small"
            class="skin-select"
          >
            <el-option 
              v-for="skin in skinStore.pieceSkins" 
              :key="skin.id"
              :label="skin.name"
              :value="skin.id"
            >
              <div class="skin-option">
                <span class="piece-preview" :style="{ color: skin.redColor }">帅</span>
                <span class="piece-preview" :style="{ color: skin.blackColor }">将</span>
                <span>{{ skin.name }}</span>
              </div>
            </el-option>
          </el-select>
        </div>
      </div>
      
      <!-- Theme Toggle Section -->
      <div class="sidebar-section theme-section">
        <div class="section-title">主题</div>
        <div class="theme-toggle">
          <button 
            class="theme-btn"
            :class="{ active: themeStore.theme === 'light' }"
            @click="themeStore.setTheme('light')"
            title="浅色模式"
          >
            <el-icon><Sunny /></el-icon>
          </button>
          <button 
            class="theme-btn"
            :class="{ active: themeStore.theme === 'system' }"
            @click="themeStore.setTheme('system')"
            title="跟随系统"
          >
            <el-icon><MostlyCloudy /></el-icon>
          </button>
          <button 
            class="theme-btn"
            :class="{ active: themeStore.theme === 'dark' }"
            @click="themeStore.setTheme('dark')"
            title="深色模式"
          >
            <el-icon><Moon /></el-icon>
          </button>
        </div>
      </div>
      
      <!-- User Section -->
      <div class="sidebar-section user-section">
        <template v-if="isAuthenticated">
          <div class="user-info">
            <el-avatar :size="36" class="user-avatar">
              {{ username[0]?.toUpperCase() }}
            </el-avatar>
            <span class="username">{{ username }}</span>
          </div>
          <button class="logout-btn" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>
            <span>退出登录</span>
          </button>
        </template>
        <template v-else>
          <button class="login-btn" @click="handleLogin">
            登录 / 注册
          </button>
        </template>
      </div>
    </div>
  </el-drawer>
</template>

<style lang="scss" scoped>
.fixed-sidebar {
  position: fixed;
  top: 0;
  left: 0;
  width: var(--sidebar-width, 240px);
  height: 100vh;
  background-color: var(--panel-bg);
  border-right: 1px solid var(--border-color);
  z-index: 99;
  overflow-y: auto;
  
  &:not(.visible) {
    display: none;
  }
}

.sidebar-content {
  padding: 16px;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 8px 0;
  
  .logo-icon {
    font-size: 28px;
  }
  
  .logo-title-row {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .logo-text {
    font-size: 22px;
    font-weight: 600;
    color: var(--text-color);
  }

  .logo-credit {
    font-size: 11px;
    font-weight: 400;
    color: var(--text-secondary);
    line-height: 1.2;
  }
}

.close-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  background: none;
  border: none;
  color: var(--text-secondary);
  cursor: pointer;
  border-radius: 6px;
  
  &:hover {
    background-color: var(--hover-bg);
    color: var(--text-color);
  }
}

.sidebar-section.recent-files-section {
  display: none;
}

.sidebar-section {
  .section-title {
    font-size: 11px;
    color: var(--text-secondary);
    margin-bottom: 8px;
    text-transform: uppercase;
    letter-spacing: 0.5px;
    font-weight: 500;
  }
}

.sidebar-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  color: var(--text-color);
  transition: background-color 0.2s;
  font-size: 16px;
  
  &:hover {
    background-color: var(--hover-bg);
  }
  
  &.active {
    background-color: var(--primary-bg);
    color: var(--primary-color);
  }
  
  .el-icon {
    font-size: 22px;
  }
}

.empty-hint {
  font-size: 12px;
  color: var(--text-muted);
  padding: 8px 12px;
}

.sidebar-spacer {
  flex: 1;
}

// Skin selector styles
.skin-section {
  .skin-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    
    .skin-label {
      font-size: 14px;
      color: var(--text-secondary);
      min-width: 32px;
    }
    
    .skin-select {
      flex: 1;

      :deep(.el-select__wrapper),
      :deep(.el-input__inner) {
        font-size: 14px;
      }
    }
  }
}

.skin-option {
  display: flex;
  align-items: center;
  gap: 8px;
  
  .skin-preview {
    width: 16px;
    height: 16px;
    border-radius: 3px;
    border: 1px solid var(--border-color);
  }
  
  .piece-preview {
    font-size: 14px;
    font-weight: bold;
  }
}

// Theme toggle styles
.theme-section {
  .theme-toggle {
    display: flex;
    gap: 4px;
    background-color: var(--item-bg);
    padding: 4px;
    border-radius: 8px;
  }
  
  .theme-btn {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 8px;
    background: none;
    border: none;
    color: var(--text-secondary);
    cursor: pointer;
    border-radius: 6px;
    transition: all 0.2s;
    
    &:hover {
      color: var(--text-color);
      background-color: var(--hover-bg);
    }
    
    &.active {
      color: var(--primary-color);
      background-color: var(--panel-bg);
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
    }
  }
}

// User section styles
.user-section {
  padding-top: 16px;
  border-top: 1px solid var(--border-color);
  
  .user-info {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
    
    .user-avatar {
      background-color: var(--primary-color);
      color: white;
    }
    
    .username {
      font-size: 14px;
      font-weight: 500;
      color: var(--text-color);
    }
  }
  
  .logout-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    width: 100%;
    padding: 10px;
    background: none;
    border: 1px solid var(--border-color);
    color: var(--text-secondary);
    cursor: pointer;
    border-radius: 8px;
    font-size: 13px;
    transition: all 0.2s;
    
    &:hover {
      color: var(--error-color);
      border-color: var(--error-color);
      background-color: rgba(244, 67, 54, 0.1);
    }
  }
  
  .login-btn {
    width: 100%;
    padding: 12px;
    background-color: var(--primary-color);
    border: none;
    color: white;
    cursor: pointer;
    border-radius: 8px;
    font-size: 14px;
    font-weight: 500;
    transition: all 0.2s;
    
    &:hover {
      background-color: var(--primary-dark);
    }
  }
}
</style>

<style lang="scss">
.app-drawer-overlay {
  .el-drawer__body {
    padding: 0;
    background-color: var(--panel-bg);
  }
}
</style>
