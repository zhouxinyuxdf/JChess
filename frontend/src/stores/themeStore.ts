import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

type Theme = 'light' | 'dark' | 'system'

export const useThemeStore = defineStore('theme', () => {
  const theme = ref<Theme>('system')
  
  const resolvedTheme = computed(() => {
    if (theme.value === 'system') {
      return window.matchMedia('(prefers-color-scheme: dark)').matches 
        ? 'dark' : 'light'
    }
    return theme.value
  })
  
  function applyTheme() {
    document.documentElement.setAttribute('data-theme', theme.value)
    // For Element Plus dark mode
    if (resolvedTheme.value === 'dark') {
      document.documentElement.classList.add('dark')
    } else {
      document.documentElement.classList.remove('dark')
    }
  }
  
  function setTheme(newTheme: Theme) {
    theme.value = newTheme
    localStorage.setItem('theme', newTheme)
    applyTheme()
  }
  
  function initTheme() {
    const saved = localStorage.getItem('theme') as Theme | null
    theme.value = saved || 'system'
    applyTheme()
    
    // Listen for system preference changes
    window.matchMedia('(prefers-color-scheme: dark)')
      .addEventListener('change', () => {
        if (theme.value === 'system') {
          applyTheme()
        }
      })
  }
  
  return { theme, resolvedTheme, setTheme, initTheme }
})
