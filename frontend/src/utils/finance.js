const numberFormat = new Intl.NumberFormat('zh-CN', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

export function formatMoney(value) {
  return numberFormat.format(Number(value ?? 0))
}

function pad(value) {
  return String(value).padStart(2, '0')
}

export function localMonth(date = new Date()) {
  return [date.getFullYear(), pad(date.getMonth() + 1)].join('-')
}

export function localDate(date = new Date()) {
  return [localMonth(date), pad(date.getDate())].join('-')
}

export function localDateTime(date = new Date()) {
  return localDate(date) + ' ' + [date.getHours(), date.getMinutes(), date.getSeconds()].map(pad).join(':')
}

export function monthRange(month) {
  const [year, monthNumber] = month.split('-').map(Number)
  return {
    startTime: month + '-01',
    endTime: localDate(new Date(year, monthNumber, 0)),
  }
}
