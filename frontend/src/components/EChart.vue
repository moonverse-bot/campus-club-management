<template>
  <div class="echart-wrapper" :style="{ height }">
    <div v-show="hasData" ref="chartRef" class="echart"></div>
    <el-empty v-if="!hasData" description="暂无数据" :image-size="70" />
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '280px' },
  hasData: { type: Boolean, default: true }
})

const chartRef = ref()
let chart = null

const render = () => {
  if (!props.hasData || !chartRef.value) return
  if (!chart) {
    chart = echarts.init(chartRef.value)
  }
  chart.setOption(props.option, true)
  chart.resize()
}

const handleResize = () => {
  chart?.resize()
}

onMounted(async () => {
  await nextTick()
  render()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})

watch(() => props.hasData, async () => {
  await nextTick()
  render()
})

watch(() => props.option, () => render(), { deep: true })
</script>

<style lang="scss" scoped>
.echart-wrapper {
  width: 100%;
  position: relative;

  .echart {
    width: 100%;
    height: 100%;
  }
}
</style>
