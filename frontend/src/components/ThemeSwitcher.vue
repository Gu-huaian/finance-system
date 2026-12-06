<template>
  <el-dropdown trigger="click" placement="bottom-end" @command="selectTheme">
    <button
      class="theme-button"
      type="button"
      :aria-label="'切换主题，当前为' + active.label"
      title="切换主题"
    >
      <el-icon><component :is="themeIcon" /></el-icon>
      <span>{{ active.label }}</span>
      <el-icon class="theme-arrow"><ArrowDown /></el-icon>
    </button>

    <template #dropdown>
      <el-dropdown-menu class="theme-menu">
        <el-dropdown-item v-for="choice in themeChoices" :key="choice.id" :command="choice.id">
          <span class="theme-option" :aria-label="choice.label + (theme === choice.id ? '，当前主题' : '')">
            <span class="theme-swatch" :style="{ background: choice.swatches[0], color: choice.swatches[1] }" aria-hidden="true"></span>
            <span>{{ choice.label }}</span>
            <el-icon v-if="theme === choice.id" class="theme-check" aria-hidden="true"><Check /></el-icon>
          </span>
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup>
import { computed } from 'vue'
import { ArrowDown, Brush, Check, Moon } from '@element-plus/icons-vue'
import { selectTheme, theme, themeChoices } from '../stores/appearance'

const active = computed(() => themeChoices.find(({ id }) => id === theme.value))
const themeIcon = computed(() => ['night', 'black'].includes(theme.value) ? Moon : Brush)
</script>

<style scoped>
.theme-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  min-height: 34px;
  padding: 0 9px;
  border: 1px solid var(--line);
  border-radius: 8px;
  color: var(--text);
  background: var(--surface);
  white-space: nowrap;
  cursor: pointer;
  font-size: 12px;
  font-weight: 620;
}
.theme-button:hover { color: var(--primary); background: var(--accent-soft); }
.theme-button .el-icon { font-size: 15px; }
.theme-button .theme-arrow { font-size: 10px; color: var(--muted); }
.theme-option { display: grid; width: 118px; grid-template-columns: 23px 1fr 15px; gap: 8px; align-items: center; }
.theme-swatch { width: 22px; height: 16px; border-radius: 4px; border: 1px solid var(--control-line); display: grid; place-items: center; }
.theme-swatch::after { content: ''; width: 8px; height: 5px; border-radius: 2px; background: currentColor; }
.theme-check { color: var(--primary); }
@media (max-width: 440px) {
  .theme-button { padding-inline: 7px; }
  .theme-button .theme-arrow { display: none; }
}
</style>
