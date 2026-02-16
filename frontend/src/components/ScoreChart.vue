<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { LineChart } from 'echarts/charts'
import {
  TitleComponent,
  TooltipComponent,
  GridComponent,
  MarkLineComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { EChartsOption } from 'echarts'

// Register ECharts components
use([
  TitleComponent,
  TooltipComponent,
  GridComponent,
  MarkLineComponent,
  LineChart,
  CanvasRenderer
])

interface ScorePoint {
  moveNumber: number
  score: number
  notation?: string
}

interface Props {
  scores: ScorePoint[]
  currentMoveNumber?: number
}

const props = withDefaults(defineProps<Props>(), {
  currentMoveNumber: 0
})

const emit = defineEmits<{
  'select-move': [moveNumber: number]
}>()

const chartRef = ref<InstanceType<typeof VChart> | null>(null)
const chartWrapperRef = ref<HTMLElement | null>(null)
let intersectionObserver: IntersectionObserver | null = null

// Clamp score to [-1000, 1000] range like TChess
function clampScore(score: number): number {
  return Math.max(-1000, Math.min(1000, score))
}

const chartOption = computed<EChartsOption>(() => {
  const data = props.scores.map(s => ({
    value: [s.moveNumber, clampScore(s.score)],
    notation: s.notation
  }))

  return {
    backgroundColor: 'transparent',
    grid: {
      left: 50,
      right: 30,
      top: 30,
      bottom: 35,
      containLabel: false
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(50, 50, 50, 0.9)',
      borderColor: '#555',
      textStyle: {
        color: '#fff'
      },
      formatter: (params: any) => {
        const point = params[0]
        if (point) {
          const moveNum = point.data.value[0]
          const score = point.data.value[1]
          const notation = point.data.notation || ''
          const scoreDisplay = score > 0 ? `+${(score / 100).toFixed(2)}` : (score / 100).toFixed(2)
          return `<div style="font-size: 13px">
            <div>第 ${moveNum} 步 ${notation}</div>
            <div style="color: ${score >= 0 ? '#4CAF50' : '#F44336'}">
              评分: ${scoreDisplay}
            </div>
          </div>`
        }
        return ''
      }
    },
    xAxis: {
      type: 'value',
      name: '步数',
      nameLocation: 'end',
      nameGap: 5,
      nameTextStyle: {
        color: '#888',
        fontSize: 12
      },
      axisLine: {
        lineStyle: { color: '#555' }
      },
      axisLabel: {
        color: '#888'
      },
      splitLine: {
        show: false
      },
      min: 0,
      max: (value: any) => Math.max(value.max, 10)
    },
    yAxis: {
      type: 'value',
      name: '评分',
      nameLocation: 'end',
      nameGap: 10,
      nameTextStyle: {
        color: '#888',
        fontSize: 12
      },
      min: -1000,
      max: 1000,
      interval: 500,
      axisLine: {
        lineStyle: { color: '#555' }
      },
      axisLabel: {
        color: '#888',
        formatter: (value: number) => {
          if (value === 0) return '0'
          return value > 0 ? `+${value / 100}` : `${value / 100}`
        }
      },
      splitLine: {
        lineStyle: { color: '#333', type: 'dashed' }
      }
    },
    series: [
      {
        type: 'line',
        data: data,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: {
          width: 2,
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: '#4CAF50' },  // Green at top (red winning)
              { offset: 0.5, color: '#888' },   // Gray at middle
              { offset: 1, color: '#F44336' }   // Red at bottom (black winning)
            ]
          }
        },
        itemStyle: {
          color: (params: any) => {
            const score = params.data.value[1]
            if (score > 100) return '#4CAF50'
            if (score < -100) return '#F44336'
            return '#888'
          }
        },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(76, 175, 80, 0.3)' },
              { offset: 0.5, color: 'rgba(136, 136, 136, 0.1)' },
              { offset: 1, color: 'rgba(244, 67, 54, 0.3)' }
            ]
          }
        },
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: {
            color: '#666',
            type: 'dashed'
          },
          data: [
            { yAxis: 0, label: { show: false } }
          ]
        }
      }
    ]
  }
})

function handleChartClick(params: any) {
  if (params.componentType === 'series') {
    const moveNumber = params.data.value[0]
    emit('select-move', moveNumber)
  }
}

function resizeChart() {
  nextTick(() => {
    chartRef.value?.resize?.()
  })
}

watch(
  () => props.scores.length,
  (len, prev) => {
    if (len > 0 && (prev === undefined || prev === 0)) resizeChart()
  }
)

onMounted(() => {
  const wrapper = chartWrapperRef.value
  if (wrapper && typeof IntersectionObserver !== 'undefined') {
    intersectionObserver = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting) resizeChart()
      },
      { threshold: 0.01 }
    )
    intersectionObserver.observe(wrapper)
  }
})

onUnmounted(() => {
  intersectionObserver?.disconnect()
  intersectionObserver = null
})
</script>

<template>
  <div class="score-chart-container">
    <div class="chart-header">
      <span class="title">局势图</span>
      <div class="legend">
        <span class="legend-item red">
          <span class="dot"></span>红优
        </span>
        <span class="legend-item black">
          <span class="dot"></span>黑优
        </span>
      </div>
    </div>
    <div ref="chartWrapperRef" class="chart-wrapper">
      <VChart 
        v-if="scores.length > 0"
        ref="chartRef"
        :option="chartOption" 
        autoresize
        style="width: 100%; height: 100%;"
        @click="handleChartClick"
      />
      <div v-else class="empty-chart">
        <span>分析棋局后将显示局势变化</span>
     </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.score-chart-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 280px; /* ensure chart has space when parent has no height (e.g. mobile tab) */
  background-color: var(--panel-bg);
  border-radius: 8px;
  overflow: hidden;
}

.chart-header {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background-color: var(--header-bg);
  border-bottom: 1px solid var(--border-color);

  .title {
    font-weight: 600;
    font-size: 16px;
    color: var(--text-color);
  }

  .legend {
    display: flex;
    gap: 12px;
  }

  .legend-item {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: var(--text-secondary);

    .dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
    }

    &.red .dot {
      background-color: #4CAF50;
    }

    &.black .dot {
      background-color: #F44336;
    }
  }
}

.chart-wrapper {
  flex: 1 1 auto;
  min-height: 200px; /* ensure ECharts has non-zero height to render */
  height: 0; /* trick to make flex item shrink/grow properly */
  position: relative; /* for absolute children if needed */
}

.empty-chart {
  padding: 16px;
  min-height: 180px; /* explicit min-height instead of 100% */
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center; /* center vertically */
  color: var(--text-secondary);
  font-size: 16px;
  gap: 8px;
}
</style>
