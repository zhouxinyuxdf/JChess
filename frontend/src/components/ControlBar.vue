<script setup lang="ts">
import { computed } from 'vue'
import { useEngineStore } from '@/stores/engine'

const engineStore = useEngineStore()

defineEmits<{
  first: []
  prev: []
  next: []
  last: []
  flip: []
}>()

const redButtonType = computed(() => engineStore.enginePlaysRed ? 'danger' : 'default')
const blackButtonType = computed(() => engineStore.enginePlaysBlack ? 'primary' : 'default')
</script>

<template>
  <div class="control-bar">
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
    
    <!-- Engine mode toggle buttons -->
    <el-button-group class="engine-toggle">
      <el-tooltip 
        :content="engineStore.enginePlaysRed ? '关闭引擎执红' : '引擎执红'" 
        placement="top"
      >
        <el-button 
          :type="redButtonType"
          :disabled="!engineStore.isEngineAvailable"
          @click="engineStore.toggleEngineRed()"
        >
          <el-icon v-if="!engineStore.enginePlaysRed"><UserFilled /></el-icon> 
          <el-icon v-if="engineStore.enginePlaysRed"><Cpu /></el-icon>
          红方
        </el-button>
      </el-tooltip>
      <el-tooltip 
        :content="engineStore.enginePlaysBlack ? '关闭引擎执黑' : '引擎执黑'" 
        placement="top"
      >
        <el-button 
          :type="blackButtonType"
          :disabled="!engineStore.isEngineAvailable"
          @click="engineStore.toggleEngineBlack()"
        >
        <el-icon v-if="!engineStore.enginePlaysBlack"><UserFilled /></el-icon> 
        <el-icon v-if="engineStore.enginePlaysBlack"><Cpu /></el-icon>
          黑方
        </el-button>
      </el-tooltip>
    </el-button-group>
    
    <!-- el-tooltip content="翻转棋盘" placement="top">
      <el-button @click="$emit('flip')">
        <el-icon><Refresh /></el-icon>
      </el-button>
    </el-tooltip -->
  </div>
</template>

<style lang="scss" scoped>
.control-bar {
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

.engine-toggle {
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
    
    &.is-disabled {
      opacity: 0.5;
    }
  }
}
</style>
