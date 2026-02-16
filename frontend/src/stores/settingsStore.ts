import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useSettingsStore = defineStore('settings', () => {
  // Show legal moves when piece is selected
  const showLegalMoves = ref(false)
  
  // Load settings from localStorage
  const loadSettings = () => {
    const saved = localStorage.getItem('xiangqi-settings')
    if (saved) {
      try {
        const settings = JSON.parse(saved)
        showLegalMoves.value = settings.showLegalMoves ?? false
      } catch (e) {
        console.error('Failed to load settings:', e)
      }
    }
  }
  
  // Save settings to localStorage
  const saveSettings = () => {
    const settings = {
      showLegalMoves: showLegalMoves.value
    }
    localStorage.setItem('xiangqi-settings', JSON.stringify(settings))
  }
  
  // Toggle show legal moves
  const toggleShowLegalMoves = () => {
    showLegalMoves.value = !showLegalMoves.value
    saveSettings()
  }
  
  // Initialize
  loadSettings()
  
  return {
    showLegalMoves,
    toggleShowLegalMoves,
    saveSettings
  }
})
