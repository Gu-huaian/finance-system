import { createApp } from 'vue'
import { createPinia } from 'pinia'
import {
  ElAlert, ElButton, ElCard, ElCol, ElConfigProvider, ElDatePicker, ElDialog,
  ElDivider, ElDropdown, ElDropdownItem, ElDropdownMenu, ElEmpty, ElForm,
  ElFormItem, ElIcon, ElInput, ElInputNumber, ElLoading, ElOption, ElOptionGroup,
  ElPagination, ElProgress, ElRadio, ElRadioButton, ElRadioGroup, ElRow,
  ElSelect, ElSlider, ElSwitch, ElTable, ElTableColumn, ElTabPane, ElTabs, ElTag,
} from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import './theme.css'
import './style.css'
import './stores/appearance'
import App from './App.vue'
import router from './router'

const app = createApp(App)

app.use(createPinia())
const components = [
  ElAlert, ElButton, ElCard, ElCol, ElConfigProvider, ElDatePicker, ElDialog,
  ElDivider, ElDropdown, ElDropdownItem, ElDropdownMenu, ElEmpty, ElForm,
  ElFormItem, ElIcon, ElInput, ElInputNumber, ElOption, ElOptionGroup,
  ElPagination, ElProgress, ElRadio, ElRadioButton, ElRadioGroup, ElRow,
  ElSelect, ElSlider, ElSwitch, ElTable, ElTableColumn, ElTabPane, ElTabs, ElTag,
]
components.forEach((component) => app.component(component.name, component))
app.directive('loading', ElLoading.directive)
app.use(router)

app.mount('#app')
