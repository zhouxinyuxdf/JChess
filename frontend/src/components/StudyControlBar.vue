<script setup lang="ts">
import type { Side } from '@/types'

defineEmits<{
  first: []
  prev: []
  next: []
  last: []
  flip: []
  'update:redRobot': [value: boolean]
  'update:blackRobot': [value: boolean]
}>()

defineProps<{
  redRobot: boolean
  blackRobot: boolean
  currentSide: Side
}>()
</script>

<template>
  <div class="study-control-bar">
    <el-button-group>
      <el-tooltip content="回到开局 (Home)" placement="top">
        <el-button @click="$emit('first')">
          <el-icon><DArrowLeft /></el-icon>
        </el-button>
      </el-tooltip>
      <el-tooltip content="后退一步 (←)" placement="top">
        <el-button @click="$emit('prev')">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
      </el-tooltip>
      <el-tooltip content="前进一步 (→)" placement="top">
        <el-button @click="$emit('next')">
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </el-tooltip>
      <el-tooltip content="到最后 (End)" placement="top">
        <el-button @click="$emit('last')">
          <el-icon><DArrowRight /></el-icon>
        </el-button>
      </el-tooltip>
    </el-button-group>

    <el-divider direction="vertical" />

    <!-- Study mode: Robot plays from notation (Platform icon) -->
    <el-button-group class="robot-toggle">
      <el-tooltip
        :content="redRobot ? '关闭自动执红' : '自动执红（按棋谱走子）'"
        placement="top"
      >
        <el-button
          :type="redRobot ? 'danger' : 'default'"
          @click="$emit('update:redRobot', !redRobot)"
        >
          <el-icon v-if="!redRobot"><UserFilled /></el-icon>
          <el-icon v-if="redRobot"><VideoPlay /></el-icon>
          红方
        </el-button>
      </el-tooltip>
      <el-tooltip
        :content="blackRobot ? '关闭自动执黑' : '自动执黑（按棋谱走子）'"
        placement="top"
      >
        <el-button
          :type="blackRobot ? 'primary' : 'default'"
          @click="$emit('update:blackRobot', !blackRobot)"
        >
          <el-icon v-if="!blackRobot"><UserFilled /></el-icon>
          <el-icon v-if="blackRobot"><VideoPlay /></el-icon>
          黑方
        </el-button>
      </el-tooltip>
    </el-button-group>

    <el-tooltip content="翻转棋盘" placement="top">
      <el-button @click="$emit('flip')">
        <el-icon><Refresh /></el-icon>
      </el-button>
    </el-tooltip>
  </div>
</template>

<style lang="scss" scoped>
.study-control-bar {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  padding: 12px;
  background-color: var(--panel-bg);
  border-radius: 8px;
}

.el-divider--vertical {
  height: 24px;
  margin: 0 8px;
}

.el-button-group {
  .el-button {
    background-color: var(--button-bg);
    border-color: var(--border-color);
    color: var(--text-color);

    &:hover {
      background-color: var(--hover-bg);
      border-color: var(--primary-color);
      color: var(--primary-color);
    }
  }
}

.robot-toggle {
  .el-button {
    &.el-button--danger {
      background-color: #c45656;
      border-color: #c45656;
      color: #fff;

      &:hover {
        background-color: #b54747;
        border-color: #b54747;
      }
    }

    &.el-button--primary {
      background-color: var(--primary-color);
      border-color: var(--primary-color);
      color: #fff;

      &:hover {
        background-color: var(--primary-hover);
        border-color: var(--primary-hover);
      }
    }
  }
}
</style>
