<script setup lang="ts">
import { computed } from 'vue'
import type { MoveNode } from '@/types'

interface Props {
  moves: MoveNode[]
  currentNodeId: string
  /** When true, only show moves up to and including current (e.g. guess-next-move mode) */
  maskFutureMoves?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  maskFutureMoves: false
})

const emit = defineEmits<{
  selectMove: [nodeId: string]
}>()

const moveList = computed(() => {
  const withMoves = props.moves.filter(node => node.move !== null)
  if (!props.maskFutureMoves) return withMoves
  const currentIndex = withMoves.findIndex(n => n.id === props.currentNodeId)
  if (currentIndex < 0) return withMoves
  return withMoves.slice(0, currentIndex + 1)
})

function getMoveNumber(index: number): string {
  return Math.floor(index / 2 + 1).toString()
}

function isRedMove(index: number): boolean {
  return index % 2 === 0
}

function hasBranch(node: MoveNode): boolean {
  return node.children != null && node.children.length > 1
}
</script>

<template>
  <div class="move-list">
    <div class="move-list-header">
      <span class="title">招法记录</span>
    </div>
    <div class="move-list-content">
      <div class="move-list-inner">
        <div 
          v-for="(node, index) in moveList" 
          :key="node.id"
          class="move-item"
          :class="{ 
            active: node.id === currentNodeId,
            'red-move': isRedMove(index),
            'black-move': !isRedMove(index)
          }"
          @click="emit('selectMove', node.id)"
        >
          <span v-if="isRedMove(index)" class="move-number">{{ getMoveNumber(index) }}.</span>
          <span class="move-notation">{{ node.move?.notation }}</span>
          <span v-if="node.comment" class="has-comment" title="有评论">✎</span>
          <span v-if="hasBranch(node)" class="has-branch">*</span>
        </div>
        <div v-if="moveList.length === 0" class="empty-hint">
          点击棋盘开始记录招法
        </div>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.move-list {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: var(--panel-bg);
  border-radius: 8px;
  overflow: hidden;
}

.move-list-header {
  padding: 14px 18px;
  background-color: var(--header-bg);
  border-bottom: 1px solid var(--border-color);
  
  .title {
    font-weight: 600;
    font-size: 18px;
    color: var(--text-color);
  }
}

.move-list-content {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.move-list-inner {
  display: flex;
  flex-wrap: wrap;
  align-content: flex-start;
  gap: 4px;
}

.move-item {
  display: inline-flex;
  align-items: center;
  padding: 6px 10px;
  border-radius: 4px;
  cursor: pointer;
  transition: background-color 0.2s;
  font-size: 16px;
  font-weight: bold;
  
  &:hover {
    background-color: var(--hover-bg);
  }
  
  &.active {
    background-color: var(--primary-color);
    color: white;
  }
  
  &.red-move {
    color:rgb(230, 58, 104);
  }
  
  &.black-move {
    color: var(--text-color);
  }
  
  &.active.red-move,
  &.active.black-move {
    color: white;
  }
}

.move-number {
  margin-right: 4px;
  color: var(--text-secondary);
  font-weight: 500;
  
  .active & {
    color: white;
  }
}

.move-notation {
    font-family: 'PingFang SC', 'Microsoft YaHei', 'Hiragino Sans GB', 'WenQuanYi Micro Hei', sans-serif;

}

.has-comment,
.has-branch {
  margin-left: 2px;
  color: var(--accent-color);
  font-weight: bold;
  font-size: 24px;
  
  .active & {
    color: white;
  }
}

.empty-hint {
  width: 100%;
  text-align: center;
  color: var(--text-secondary);
  padding: 20px;
  font-size: 16px;
}
</style>
