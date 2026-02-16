import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface BoardSkin {
  id: string
  name: string
  boardBg: string
  gridColor: string
  riverBg: string
  riverTextColor: string
  borderColor: string
}

export interface PieceSkin {
  id: string
  name: string
  redColor: string
  blackColor: string
  pieceBg: string
  textStyle: 'fill' | 'stroke'
}

const BOARD_SKINS: BoardSkin[] = [
  { 
    id: 'classic', 
    name: '经典木纹', 
    boardBg: '#D4A574', 
    gridColor: '#3E2723', 
    riverBg: 'rgba(139,69,19,0.15)', 
    riverTextColor: '#5D4E37',
    borderColor: '#4a4a4a' 
  },
  { 
    id: 'dark-wood', 
    name: '深色胡桃', 
    boardBg: '#8B4513', 
    gridColor: '#2C1810', 
    riverBg: 'rgba(0,0,0,0.2)', 
    riverTextColor: '#D4A574',
    borderColor: '#1a1a1a' 
  },
  { 
    id: 'green', 
    name: '绿色棋盘', 
    boardBg: '#228B22', 
    gridColor: '#1A5A1A', 
    riverBg: 'rgba(0,100,0,0.2)', 
    riverTextColor: '#90EE90',
    borderColor: '#0d3d0d' 
  },
  { 
    id: 'blue', 
    name: '蓝色海洋', 
    boardBg: '#4A90A4', 
    gridColor: '#2C5F6E', 
    riverBg: 'rgba(0,100,150,0.2)', 
    riverTextColor: '#B0E0E6',
    borderColor: '#1e4a5a' 
  },
  { 
    id: 'paper', 
    name: '纸质简约', 
    boardBg: '#F5F5DC', 
    gridColor: '#666666', 
    riverBg: 'rgba(200,200,200,0.3)', 
    riverTextColor: '#555555',
    borderColor: '#999999' 
  },
  { 
    id: 'night', 
    name: '夜间模式', 
    boardBg: '#2C2C2C', 
    gridColor: '#555555', 
    riverBg: 'rgba(100,100,100,0.3)', 
    riverTextColor: '#888888',
    borderColor: '#444444' 
  },
]

const PIECE_SKINS: PieceSkin[] = [
  { 
    id: 'traditional', 
    name: '传统红黑', 
    redColor: '#B71C1C', 
    blackColor: '#0D7377', 
    pieceBg: '#FFFFFF', 
    textStyle: 'fill' 
  },
  { 
    id: 'classic', 
    name: '经典配色', 
    redColor: '#C62828', 
    blackColor: '#212121', 
    pieceBg: '#FFF8E1', 
    textStyle: 'fill' 
  },
  { 
    id: 'jade', 
    name: '玉石风格', 
    redColor: '#8B0000', 
    blackColor: '#006400', 
    pieceBg: '#F0FFF0', 
    textStyle: 'fill' 
  },
  { 
    id: 'gold', 
    name: '金银棋子', 
    redColor: '#B8860B', 
    blackColor: '#708090', 
    pieceBg: '#FFFAF0', 
    textStyle: 'fill' 
  },
  { 
    id: 'contrast', 
    name: '高对比度', 
    redColor: '#FF0000', 
    blackColor: '#000000', 
    pieceBg: '#FFFFFF', 
    textStyle: 'fill' 
  },
]

export const useSkinStore = defineStore('skin', () => {
  const boardSkinId = ref('classic')
  const pieceSkinId = ref('traditional')
  
  const boardSkin = computed(() => 
    BOARD_SKINS.find(s => s.id === boardSkinId.value) || BOARD_SKINS[0]
  )
  
  const pieceSkin = computed(() => 
    PIECE_SKINS.find(s => s.id === pieceSkinId.value) || PIECE_SKINS[0]
  )
  
  const boardSkins = BOARD_SKINS
  const pieceSkins = PIECE_SKINS
  
  function setBoardSkin(id: string) {
    boardSkinId.value = id
    localStorage.setItem('boardSkin', id)
  }
  
  function setPieceSkin(id: string) {
    pieceSkinId.value = id
    localStorage.setItem('pieceSkin', id)
  }
  
  function initSkins() {
    boardSkinId.value = localStorage.getItem('boardSkin') || 'classic'
    pieceSkinId.value = localStorage.getItem('pieceSkin') || 'traditional'
  }
  
  return {
    boardSkinId, 
    pieceSkinId,
    boardSkin, 
    pieceSkin,
    boardSkins,
    pieceSkins,
    setBoardSkin, 
    setPieceSkin, 
    initSkins
  }
})
