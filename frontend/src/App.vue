<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/themeStore'
import { useSkinStore } from '@/stores/skinStore'
import { useLayoutStore } from '@/stores/layoutStore'
import AppDrawer from '@/components/layout/AppDrawer.vue'
import MobileBottomBar from '@/components/layout/MobileBottomBar.vue'
import { onMounted, onUnmounted } from 'vue'

const route = useRoute()
const authStore = useAuthStore()
const themeStore = useThemeStore()
const skinStore = useSkinStore()
const layoutStore = useLayoutStore()

const isGuestRoute = computed(() => route.path === '/login' || route.path === '/register')

// --- Temporary debug overlay (commented for later use) ---
// const viewport = ref({ w: window.innerWidth, h: window.innerHeight })
// function updateViewport() {
//   viewport.value = { w: window.innerWidth, h: window.innerHeight }
// }
// const CHESS_FONT_STACK = ['STKaiti', 'KaiTi', 'SimSun'] as const
// const chessPieceFont = ref<string>('…')
// function updateChessFont() {
//   const spec = 'bold 32px'
//   let resolved = 'serif'
//   for (const name of CHESS_FONT_STACK) {
//     if (document.fonts.check(`${spec} "${name}"`)) {
//       resolved = name
//       break
//     }
//   }
//   chessPieceFont.value = resolved
// }
// --- end temporary debug overlay ---

function closeSidebar() {
  if (!layoutStore.isLargeDesktop) {
    layoutStore.setSidebarVisible(false)
  }
}

onMounted(() => {
  // Initialize stores
  authStore.initAuth()
  themeStore.initTheme()
  skinStore.initSkins()
  layoutStore.initLayout()
  // Temporary debug overlay:
  // window.addEventListener('resize', updateViewport)
  // updateViewport()
  // updateChessFont()
  // document.fonts.ready.then(updateChessFont)
})

onUnmounted(() => {
  layoutStore.destroyLayout()
  // Temporary debug overlay: window.removeEventListener('resize', updateViewport)
})
</script>

<template>
  <div 
    class="app-container" 
    :class="{ 
      'sidebar-visible': layoutStore.sidebarVisible,
      'is-mobile': layoutStore.isMobile,
      'is-tablet': layoutStore.isTablet,
      'is-desktop': layoutStore.isDesktop,
      'is-large-desktop': layoutStore.isLargeDesktop,
      'guest-route': isGuestRoute
    }"
  >
    <AppDrawer 
      v-if="!isGuestRoute"
      :visible="layoutStore.sidebarVisible"
      :mode="layoutStore.isLargeDesktop ? 'fixed' : 'overlay'"
      @close="closeSidebar"
    />
    <main class="main-content">
      <router-view />
    </main>
    <MobileBottomBar 
      v-if="layoutStore.isMobile && !isGuestRoute"
      @toggle-menu="layoutStore.toggleSidebar"
    />
    <!-- Temporary debug overlay (commented for later use): viewport W×H and chess piece font
    <div
      class="viewport-debug"
      aria-hidden="true"
    >
      <span>{{ viewport.w }} × {{ viewport.h }}</span>
      <span class="viewport-debug-sep">|</span>
      <span>font: {{ chessPieceFont }}</span>
    </div>
    -->
  </div>
</template>

<style lang="scss">
.app-container {
  height: 100vh;
  height: 100dvh; /* iPad Pro 11": fit 834×1194 / 1194×834 viewport */
  display: flex;
  flex-direction: column;
  background-color: var(--bg-color);
  color: var(--text-color);
  overflow: hidden;
}

.main-content {
  flex: 1;
  padding: 16px;
  transition: margin-left 0.3s ease;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* Login/register: full page, no sidebar or bottom bar */
.app-container.guest-route .main-content {
  margin-left: 0 !important;
  padding: 0;
  overflow: auto;
}

// Only large desktop (>= 1200px) uses fixed sidebar with content shift; tablet and medium desktop use overlay drawer
.is-large-desktop.sidebar-visible .main-content {
  margin-left: var(--sidebar-width, 240px);
}

.is-large-desktop:not(.sidebar-visible) .main-content,
.is-desktop:not(.is-large-desktop) .main-content,
.is-tablet .main-content {
  margin-left: 0;
}

// Mobile: sidebar overlay, bottom bar padding, allow vertical scroll for full page
.is-mobile .main-content {
  margin-left: 0;
  padding-bottom: calc(56px + env(safe-area-inset-bottom, 0px));
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
}

// Temporary debug overlay (commented for later use): viewport size and chess piece font
// .viewport-debug {
//   position: fixed;
//   bottom: calc(56px + env(safe-area-inset-bottom, 0px));
//   right: 8px;
//   padding: 6px 10px;
//   font-size: 12px;
//   font-family: monospace;
//   color: #0f0;
//   background: rgba(0, 0, 0, 0.85);
//   border-radius: 6px;
//   z-index: 9999;
//   pointer-events: none;
//   display: flex;
//   align-items: center;
//   gap: 6px;
// }
// .viewport-debug-sep {
//   color: rgba(0, 255, 0, 0.6);
// }
// .is-mobile .viewport-debug {
//   bottom: calc(72px + env(safe-area-inset-bottom, 0px));
// }

// CSS variable for sidebar width
:root {
  --sidebar-width: 240px;

  @media (max-width: 991px) {
    --sidebar-width: 280px;
  }
}
</style>
