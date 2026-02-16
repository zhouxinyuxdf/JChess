import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useLayoutStore = defineStore('layout', () => {
  // Panel visibility states
  const sidebarVisible = ref(true)
  const moveSectionVisible = ref(true)
  const infoSectionVisible = ref(true)
  
  // Screen size detection
  const screenWidth = ref(window.innerWidth)
  const isMobile = computed(() => screenWidth.value < 768)
  const isTablet = computed(() => screenWidth.value >= 768 && screenWidth.value < 992)
  const isDesktop = computed(() => screenWidth.value >= 992)
  const isLargeDesktop = computed(() => screenWidth.value >= 1200)
  
  function updateScreenWidth() {
    const prevLargeDesktop = isLargeDesktop.value
    const prevTablet = isTablet.value
    const prevDesktop = isDesktop.value
    screenWidth.value = window.innerWidth
    // Only large desktop (>= 1200px) gets sidebar open by default; tablet and medium desktop (e.g. iPad Pro 11" landscape 1194px) use closed drawer
    if (isLargeDesktop.value && !prevLargeDesktop) {
      sidebarVisible.value = true
    } else if (!isLargeDesktop.value) {
      sidebarVisible.value = false
    }
    // Tablet (incl. portrait): only move panel by default, info panel hidden
    if (isTablet.value && !prevTablet) {
      moveSectionVisible.value = true
      infoSectionVisible.value = false
    }
    // Desktop (incl. iPad landscape): show both panels when entering from mobile
    if (isDesktop.value && !prevDesktop) {
      moveSectionVisible.value = true
      infoSectionVisible.value = true
    }
  }
  
  function toggleSidebar() {
    sidebarVisible.value = !sidebarVisible.value
  }
  
  function toggleMoveSection() {
    moveSectionVisible.value = !moveSectionVisible.value
  }
  
  function toggleInfoSection() {
    infoSectionVisible.value = !infoSectionVisible.value
  }
  
  function setSidebarVisible(visible: boolean) {
    sidebarVisible.value = visible
  }
  
  function initLayout() {
    // Sync with actual viewport on mount (iPad Chrome can report wrong width until after mount)
    screenWidth.value = window.innerWidth

    // Set initial states based on screen size
    // Sidebar open only on large desktop (>= 1200px); tablet and iPad Pro 11" landscape (1194px) start with closed drawer
    sidebarVisible.value = isLargeDesktop.value
    moveSectionVisible.value = true
    // Info panel visible by default on desktop only; tablet portrait shows only move panel
    infoSectionVisible.value = isDesktop.value

    // Listen for resize and orientation change (orientationchange fires on iPad when rotating)
    window.addEventListener('resize', updateScreenWidth)
    window.addEventListener('orientationchange', updateScreenWidth)

    // Delayed sync: iPad Chrome sometimes reports final viewport only after first paint
    setTimeout(updateScreenWidth, 100)
  }

  function destroyLayout() {
    window.removeEventListener('resize', updateScreenWidth)
    window.removeEventListener('orientationchange', updateScreenWidth)
  }
  
  return {
    // State
    sidebarVisible,
    moveSectionVisible,
    infoSectionVisible,
    screenWidth,
    
    // Computed
    isMobile,
    isTablet,
    isDesktop,
    isLargeDesktop,
    
    // Actions
    toggleSidebar,
    toggleMoveSection,
    toggleInfoSection,
    setSidebarVisible,
    updateScreenWidth,
    initLayout,
    destroyLayout
  }
})
