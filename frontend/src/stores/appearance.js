import { readonly, ref } from 'vue'

const themeKey = 'finance_theme'
export const themeChoices = [
  { id: 'fresh', label: '浅紫', swatches: ['#e4d8fa', '#6b4fc4'] },
  { id: 'night', label: '夜间', swatches: ['#1b2538', '#a5b9ff'] },
  { id: 'black', label: '纯黑', swatches: ['#080808', '#f2f2f2'] },
  { id: 'white', label: '纯白', swatches: ['#fff', '#202020'] },
  { id: 'sand', label: '暖砂', swatches: ['#f4e8d7', '#85502f'] },
]

function isTheme(value) {
  return themeChoices.some(({ id }) => id === value)
}

function readTheme() {
  try {
    const saved = localStorage.getItem(themeKey)
    return isTheme(saved) ? saved : 'fresh'
  } catch {
    return 'fresh'
  }
}

const selected = ref(readTheme())
export const theme = readonly(selected)

function applyTheme(value) {
  document.documentElement.dataset.theme = value
  document.documentElement.classList.toggle('dark', value === 'night' || value === 'black')
}

applyTheme(selected.value)

export function selectTheme(value) {
  if (!isTheme(value)) return
  applyTheme(value)
  selected.value = value
  try {
    localStorage.setItem(themeKey, value)
  } catch {
    // The theme can still change when browser storage is unavailable.
  }
}
