<template>
  <el-select
    :model-value="modelValue"
    :aria-label="label"
    class="chart-mode-select"
    size="small"
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <template #prefix><el-icon><DataAnalysis /></el-icon></template>
    <el-option
      v-for="choice in choices"
      :key="choice.value"
      :label="choice.label"
      :value="choice.value"
    />
  </el-select>
</template>

<script setup>
import { DataAnalysis } from '@element-plus/icons-vue'

defineProps({ modelValue: String, label: String, choices: Array })
defineEmits(['update:modelValue'])
</script>

<style scoped>
.chart-mode-select { width: 100px; flex: none; }
</style>
