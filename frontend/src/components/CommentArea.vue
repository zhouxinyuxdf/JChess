<script setup lang="ts">
import { ref, computed, watch } from 'vue'

interface Props {
  comment: string
  readonly?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  readonly: false
})

const emit = defineEmits<{
  'update:comment': [value: string]
  save: [value: string]
}>()

const isEditing = ref(false)
const editText = ref('')
let blurSaveTimer: ReturnType<typeof setTimeout> | null = null

const displayComment = computed(() => {
  return props.comment || '点击编辑添加注解...'
})

function startEditing() {
  if (props.readonly) return
  isEditing.value = true
  editText.value = props.comment
}

function saveComment() {
  emit('update:comment', editText.value)
  emit('save', editText.value)
  isEditing.value = false
}

function cancelEditing() {
  if (blurSaveTimer) {
    clearTimeout(blurSaveTimer)
    blurSaveTimer = null
  }
  isEditing.value = false
  editText.value = props.comment
}

function handleBlur() {
  blurSaveTimer = setTimeout(() => {
    blurSaveTimer = null
    saveComment()
  }, 150)
}

watch(() => props.comment, (newVal) => {
  if (!isEditing.value) {
    editText.value = newVal
  }
})
</script>

<template>
  <div class="comment-area">
    <div class="comment-header">
      <span class="title">注解</span>
      <div class="actions">
        <template v-if="!isEditing && !readonly">
          <el-button size="small" type="primary" text class="edit-btn" @click="startEditing">
            <el-icon><Edit /></el-icon>
            编辑
          </el-button>
        </template>
        <template v-else-if="isEditing">
          <el-button size="small" type="info" text @click="cancelEditing">
            <el-icon><Close /></el-icon>
            取消
          </el-button>
        </template>
      </div>
    </div>
    <div class="comment-content">
      <template v-if="isEditing">
        <el-input
          v-model="editText"
          type="textarea"
          :rows="6"
          placeholder="添加这一步的注解..."
          @blur="handleBlur"
          @keydown.ctrl.enter="saveComment"
        />
      </template>
      <template v-else>
        <div class="comment-text" :class="{ placeholder: !comment }" @click="startEditing">
          {{ displayComment }}
        </div>
      </template>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.comment-area {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: var(--panel-bg);
  border-radius: 8px;
  overflow: hidden;
}

.comment-header {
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
  
  .actions {
    display: flex;
    gap: 8px;
  }

  .edit-btn {
    color: var(--primary-color);

    &:hover,
    &:focus {
      color: var(--primary-color);
    }

    :deep(.el-icon) {
      color: var(--primary-color);
    }
  }
}

.comment-content {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.comment-text {
  white-space: pre-wrap;
  word-wrap: break-word;
  line-height: 1.7;
  font-size: 16px;
  cursor: pointer;
  
  &.placeholder {
    color: var(--text-secondary);
    text-align: center;
  }
}

:deep(.el-textarea__inner) {
  background-color: var(--input-bg);
  color: var(--text-color);
  border-color: var(--border-color);
  font-size: 18px;
  
  &:focus {
    border-color: var(--primary-color);
  }
}
</style>
