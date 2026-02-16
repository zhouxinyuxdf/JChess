<script setup lang="ts">
import { computed } from 'vue'
import type { MoveNode } from '@/types'

interface Props {
  currentNode: MoveNode
  /** When true, hide delete buttons (e.g. study mode) */
  readOnly?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  readOnly: false
})

const emit = defineEmits<{
  selectBranch: [nodeId: string]
  deleteBranch: [nodeId: string]
}>()

const branches = computed(() => {
  if (!props.currentNode.parent) {
    return []
  }
  // Find parent node's children (siblings of current node)
  // This would need the full tree context, so we use what's available
  return props.currentNode.children
})

const hasBranches = computed(() => branches.value.length > 1)
</script>

<template>
  <div class="branch-list">
    <div class="branch-header">
      <span class="title">分支变着</span>
      <span v-if="hasBranches" class="count">{{ branches.length }}</span>
    </div>
    <div class="branch-content">
      <div v-if="branches.length > 0" class="branch-items">
        <div 
          v-for="(branch, index) in branches" 
          :key="branch.id"
          class="branch-item"
          @click="emit('selectBranch', branch.id)"
        >
          <span class="branch-index">{{ index + 1 }}.</span>
          <span class="branch-move">{{ branch.move?.notation }}</span>
          <el-button 
            v-if="index > 0 && !readOnly"
            size="small" 
            type="danger" 
            text 
            circle
            @click.stop="emit('deleteBranch', branch.id)"
          >
            <el-icon><Delete /></el-icon>
          </el-button>
        </div>
      </div>
      <div v-else class="empty-hint">
        当前位置没有分支变着
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.branch-list {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: var(--panel-bg);
  border-radius: 8px;
  overflow: hidden;
}

.branch-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px;
  background-color: var(--header-bg);
  border-bottom: 1px solid var(--border-color);
  
  .title {
    font-weight: 600;
    font-size: 18px;
    color: var(--text-color);
  }
  
  .count {
    background-color: var(--primary-color);
    color: white;
    padding: 2px 10px;
    border-radius: 10px;
    font-size: 14px;
  }
}

.branch-content {
  flex: 1;
  padding: 8px;
  overflow-y: auto;
}

.branch-items {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.branch-item {
  display: flex;
  align-items: center;
  padding: 10px 14px;
  background-color: var(--item-bg);
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.2s;
  font-size: 14px;
  
  &:hover {
    background-color: var(--hover-bg);
  }
  
  &:first-child {
    border-left: 3px solid var(--primary-color);
  }
}

.branch-index {
  margin-right: 8px;
  color: var(--text-secondary);
  font-weight: 500;
}

.branch-move {
  flex: 1;
    font-family: 'PingFang SC', 'Microsoft YaHei', 'Hiragino Sans GB', 'WenQuanYi Micro Hei', sans-serif;
}

.empty-hint {
  text-align: center;
  color: var(--text-secondary);
  padding: 20px;
  font-size: 16px;
}
</style>
