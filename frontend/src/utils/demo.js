import { localDate, localDateTime, localMonth } from './finance'

function ok(data = null) {
  return { code: 200, data }
}

function fail(msg, code = 400) {
  return { code, msg }
}

const presets = [
  { id: 1, name: '餐饮', type: 2, icon: 'food' },
  { id: 2, name: '交通', type: 2, icon: 'van' },
  { id: 3, name: '购物', type: 2, icon: 'shopping' },
  { id: 4, name: '娱乐', type: 2, icon: 'game' },
  { id: 5, name: '工资', type: 1, icon: 'money' },
  { id: 6, name: '兼职', type: 1, icon: 'briefcase' },
  { id: 7, name: '理财收益', type: 1, icon: 'trend' },
  { id: 8, name: '居住', type: 2, icon: 'home' },
].map((item, index) => ({ ...item, userId: 0, sortOrder: index + 1 }))

let nextId = 100
const users = new Map()
const sessions = new Map()
const today = new Date()
const monthNow = localMonth(today)
const demoTokenKey = 'finance_demo_session'
const previousSession = sessionStorage.getItem(demoTokenKey)
if (previousSession) {
  const [username, token] = previousSession.split(':')
  if (['demo', 'admin'].includes(username) && token) sessions.set(token, username)
}

function account(id, name, type, initialBalance) {
  return { id, name, type, initialBalance, balance: initialBalance, currency: 'CNY', status: 1, remark: '' }
}

function createUser(username, nickname, role = 'USER') {
  const id = nextId++
  const user = {
    info: { id, username, nickname, role, email: '', phone: '', createTime: localDateTime() },
    enabled: true,
    accounts: [account(nextId++, '现金', 1, 0)],
    categories: [],
    bills: [],
    budgets: [],
    records: [],
  }
  users.set(username, user)
  return user
}

const demo = createUser('demo', '小满')
const admin = createUser('admin', '管理员', 'ADMIN')
demo.password = admin.password = 'demo123'
demo.accounts = [
  account(10, '现金', 1, 860),
  account(11, '工资卡', 2, 10800),
  account(12, '支付宝', 3, 3200),
  account(13, '微信钱包', 4, 1560),
]

function addSeed(monthOffset, day, hour, type, categoryId, amount, accountId, remark) {
  const monthDate = new Date(today.getFullYear(), today.getMonth() + monthOffset, 1)
  const limit = monthOffset === 0 ? today.getDate() : 28
  const billTime = localDateTime(new Date(monthDate.getFullYear(), monthDate.getMonth(), Math.max(1, Math.min(day, limit)), hour, 15))
  demo.bills.push({ id: nextId++, userId: demo.info.id, type, categoryId, amount, accountId, billTime, remark, createTime: billTime, updateTime: billTime })
}

const pastMonths = [
  [6400, 3300], [8200, 4180], [7450, 2930], [9350, 4550], [8800, 3540],
]

pastMonths.forEach(([income, expense], i) => {
  addSeed(i - 5, 5, 9, 1, 5, income, 11, '工资到账')
  addSeed(i - 5, 12, 18, 2, 8, 1650, 11, '房租')
  addSeed(i - 5, 24, 13, 2, 1, expense - 1650, 11, '餐饮支出')
})

const day = today.getDate()
addSeed(0, day - 5, 9, 1, 5, 8500, 11, '工资到账')
addSeed(0, day - 2, 10, 1, 6, 1350, 11, '设计稿收入')
addSeed(0, day - 6, 11, 2, 8, 1560, 11, '房租')
addSeed(0, day - 4, 12, 2, 1, 721.4, 12, '工作日餐费')
addSeed(0, day - 3, 13, 2, 3, 449.9, 12, '生活用品')
addSeed(0, day - 3, 14, 2, 2, 328, 12, '交通卡充值')
addSeed(0, day - 2, 18, 2, 4, 240, 13, '周末电影')
addSeed(0, day - 1, 19, 2, 1, 129, 13, '周末聚餐')
addSeed(0, day, 12, 2, 2, 18.5, 12, '地铁通勤')
addSeed(0, day, 20, 2, 3, 168.5, 12, '超市采购')
demo.budgets.push(
  { id: nextId++, userId: demo.info.id, month: monthNow, budgetType: 1, categoryId: null, amount: 4500, warnThreshold: 80, status: 1 },
  { id: nextId++, userId: demo.info.id, month: monthNow, budgetType: 2, categoryId: 1, amount: 1000, warnThreshold: 80, status: 1 },
  { id: nextId++, userId: demo.info.id, month: monthNow, budgetType: 2, categoryId: 3, amount: 600, warnThreshold: 80, status: 1 },
)

function money(value) {
  return Math.round(Number(value) * 100) / 100
}

function liveBills(user) {
  return user.bills.filter((bill) => !bill.deleted)
}

function balanceOf(user, accountId, excluding) {
  const item = user.accounts.find(({ id }) => id === accountId)
  let cents = Math.round(Number(item.initialBalance) * 100)
  for (const bill of liveBills(user)) {
    if (bill.id === excluding) continue
    if (bill.accountId === accountId) cents += (bill.type === 1 ? 1 : -1) * Math.round(bill.amount * 100)
    if (bill.transferAccountId === accountId) cents += Math.round(bill.amount * 100)
  }
  return cents / 100
}

function visibleCategories(user) {
  return [...presets, ...user.categories].sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id)
}

function describeBill(user, bill) {
  const accountName = (id) => user.accounts.find((item) => item.id === id)?.name ?? null
  return {
    ...bill,
    accountName: accountName(bill.accountId),
    transferAccountName: accountName(bill.transferAccountId),
    categoryName: visibleCategories(user).find((item) => item.id === bill.categoryId)?.name ?? null,
  }
}

function page(items, { current = 1, size = 10 }) {
  const limit = Math.min(Math.max(Number(size), 1), 50)
  const start = (Math.max(Number(current), 1) - 1) * limit
  return { total: items.length, records: items.slice(start, start + limit) }
}

function filterBills(user, params) {
  const { type, accountId, categoryId, startTime, endTime, keyword } = params
  return liveBills(user).filter((bill) =>
    (!type || bill.type === Number(type)) &&
    (!accountId || bill.accountId === Number(accountId) || bill.transferAccountId === Number(accountId)) &&
    (!categoryId || bill.categoryId === Number(categoryId)) &&
    (!startTime || bill.billTime.slice(0, startTime.length) >= startTime) &&
    (!endTime || bill.billTime.slice(0, endTime.length) <= endTime) &&
    (!keyword || (bill.remark || '').includes(keyword)),
  ).sort((a, b) => b.billTime.localeCompare(a.billTime) || b.id - a.id)
}

function csvExport(user, params) {
  const csvCell = (value) => {
    const text = String(value ?? '')
    const safeText = /^[\s]*[=+@\-]/.test(text) ? "'" + text : text
    return '"' + safeText.replaceAll('"', '""') + '"'
  }
  const types = { 1: '收入', 2: '支出', 3: '转账' }
  const rows = [['时间', '类型', '分类', '账户', '金额', '备注']]
  for (const bill of filterBills(user, params).map((item) => describeBill(user, item))) {
    const name = bill.type === 3 ? bill.accountName + ' → ' + bill.transferAccountName : bill.accountName
    rows.push([bill.billTime, types[bill.type], bill.categoryName, name, Number(bill.amount).toFixed(2), bill.remark])
  }
  return new Blob(['\uFEFF' + rows.map((row) => row.map(csvCell).join(',')).join('\r\n')], { type: 'text/csv;charset=utf-8' })
}

function saveBill(user, body, previous) {
  const amount = Number(body.amount)
  const type = body.type
  const source = user.accounts.find((a) => a.id === body.accountId)
  const target = user.accounts.find((a) => a.id === body.transferAccountId)
  const category = visibleCategories(user).find((item) => item.id === body.categoryId && item.type === type)
  if (![1, 2, 3].includes(type)) return fail('请选择账单类型')
  if (!Number.isFinite(amount) || amount <= 0 || amount > 9999999999.99 || money(amount) !== amount) return fail('请输入大于 0 且最多两位小数的金额')
  if (!source || (!source.status && source.id !== previous?.accountId)) return fail('请选择可用的记账账户')
  if (type === 3 && (!target || target.id === source.id || (!target.status && target.id !== previous?.transferAccountId))) return fail('请选择不同且可用的转入、转出账户')
  if (type === 3 && amount > balanceOf(user, source.id, previous?.id)) return fail('转出账户余额不足')
  if (type !== 3 && !category) return fail('请选择与收支类型匹配的分类')
  const now = localDateTime()
  const billTime = body.billTime?.length === 10 ? body.billTime + ' 00:00:00' : body.billTime || now
  const saved = {
    id: previous?.id ?? nextId++,
    userId: user.info.id,
    type,
    amount,
    accountId: source.id,
    transferAccountId: type === 3 ? target.id : null,
    categoryId: type !== 3 ? category.id : null,
    billTime,
    remark: body.remark || null,
    createTime: previous?.createTime ?? now,
    updateTime: now,
  }
  if (previous) Object.assign(previous, saved)
  else user.bills.push(saved)
  return ok(describeBill(user, saved))
}

function billsRequest(user, action, id, method, body, params) {
  if (action === 'export' && method === 'get') return csvExport(user, params)
  if (!id && method === 'get') return ok(page(filterBills(user, params).map((item) => describeBill(user, item)), params))
  if (!id && method === 'post') return saveBill(user, body)
  const bill = liveBills(user).find((item) => item.id === id)
  if (!bill) return fail('账单不存在', 404)
  if (method === 'get') return ok(describeBill(user, bill))
  if (method === 'put') return saveBill(user, { ...bill, ...body }, bill)
  if (method === 'delete') bill.deleted = true
  return ok()
}

function accountsRequest(user, id, method, body) {
  const items = user.accounts
  const present = (item) => ({ ...item, balance: balanceOf(user, item.id) })
  if (!id && method === 'get') return ok(items.map(present))
  if (!id && method === 'post') {
    const item = { ...account(nextId++, body.name, body.type, Number(body.initialBalance ?? 0)), currency: body.currency || 'CNY', remark: body.remark || '' }
    items.push(item)
    return ok(present(item))
  }
  const item = items.find((a) => a.id === id)
  if (!item) return fail('账户不存在', 404)
  if (method === 'get') return ok(present(item))
  if (method === 'put') Object.assign(item, { name: body.name, type: body.type, remark: body.remark })
  if (method === 'delete') {
    if (balanceOf(user, id) !== 0 || user.bills.some((bill) => [bill.accountId, bill.transferAccountId].includes(id))) {
      item.status = 0
      return ok({ status: 0 })
    }
    items.splice(items.indexOf(item), 1)
  }
  return ok()
}

function categoriesRequest(user, id, method, body, params, isPreset = false) {
  const editable = isPreset ? presets : user.categories
  const list = isPreset ? [...presets].sort((a, b) => a.sortOrder - b.sortOrder) : visibleCategories(user)
  if (!id && method === 'get') return ok(list.filter((item) => !params.type || item.type === Number(params.type)))
  if (!id && method === 'post') {
    const item = { ...body, id: nextId++, userId: isPreset ? 0 : user.info.id }
    editable.push(item)
    return ok(item)
  }
  const item = list.find((category) => category.id === id)
  if (!item) return fail('分类不存在', 404)
  if (method === 'get') return ok(item)
  if (!editable.includes(item)) return fail('系统预设分类由管理员维护', 403)
  if (method === 'put') Object.assign(item, { name: body.name, icon: body.icon, sortOrder: body.sortOrder })
  if (method === 'delete') {
    const owners = isPreset ? [...users.values()] : [user]
    if (owners.some((owner) => owner.bills.some((bill) => bill.categoryId === id))) return fail('该分类下存在账单，请先处理相关账单')
    if (owners.some((owner) => owner.budgets.some((budget) => budget.categoryId === id))) return fail('该分类下存在预算，请先处理相关预算')
    editable.splice(editable.indexOf(item), 1)
  }
  return ok()
}

function monthTotal(user, month, type, categoryId) {
  return money(liveBills(user).filter((bill) =>
    bill.type === type && bill.billTime.startsWith(month) && (!categoryId || bill.categoryId === categoryId),
  ).reduce((sum, bill) => sum + bill.amount, 0))
}

function budgetsRequest(user, action, id, method, body, params) {
  const items = user.budgets
  const month = params.month || monthNow
  if (action === 'progress') {
    return ok(items.filter((item) => item.month === month && item.status === 1).map((item) => {
      const used = monthTotal(user, month, 2, item.categoryId)
      const progress = money(100 * used / item.amount)
      return { ...item, budgetId: item.id, used, progress, isOverBudget: used > item.amount, warned: used <= item.amount && progress >= item.warnThreshold }
    }))
  }
  if (!id && method === 'get') return ok(items.filter((item) => !params.month || item.month === month))
  if (!id && method === 'post') {
    const categoryId = body.budgetType === 1 ? null : body.categoryId
    if (items.some((item) => item.month === body.month && item.budgetType === body.budgetType && item.categoryId === categoryId)) return fail('该月份已经有相同的预算', 409)
    const item = { ...body, id: nextId++, userId: user.info.id, categoryId, status: 1, warnThreshold: body.warnThreshold ?? 80 }
    items.push(item)
    return ok(item)
  }
  const item = items.find((budget) => budget.id === id)
  if (!item) return fail('预算不存在', 404)
  if (method === 'get') return ok(item)
  if (method === 'put') Object.assign(item, { amount: body.amount, warnThreshold: body.warnThreshold ?? 80, status: body.status ?? item.status })
  if (method === 'delete') items.splice(items.indexOf(item), 1)
  return ok()
}

function statisticsRequest(user, action, params) {
  const month = params.month || monthNow
  if (action === 'summary') {
    const income = monthTotal(user, month, 1)
    const expense = monthTotal(user, month, 2)
    return ok({ month, income, expense, balance: money(income - expense) })
  }
  if (action === 'trend') {
    const count = Math.min(12, Math.max(1, Number(params.months ?? 6)))
    const months = Array.from({ length: count }, (_, i) =>
      localMonth(new Date(today.getFullYear(), today.getMonth() - count + i + 1, 1)),
    )
    return ok({ months, income: months.map((m) => monthTotal(user, m, 1)), expense: months.map((m) => monthTotal(user, m, 2)) })
  }
  if (action === 'category') {
    const type = Number(params.type ?? 2)
    const total = monthTotal(user, month, type)
    return ok(visibleCategories(user).filter((item) => item.type === type).map((item) => {
      const amount = monthTotal(user, month, type, item.id)
      return { categoryId: item.id, categoryName: item.name, amount, percent: total > 0 ? amount / total : 0 }
    }).filter((item) => item.amount > 0).sort((a, b) => b.amount - a.amount))
  }
  return fail('接口不存在', 404)
}

const categoryWords = [
  [1, /饭|餐|咖啡|奶茶/], [2, /地铁|公交|打车|交通|车费/], [3, /衣服|超市|购物|淘宝|京东/],
  [4, /电影|游戏|娱乐/], [5, /工资|薪水/], [6, /兼职|稿费/], [7, /分红|利息|理财/], [8, /房租|物业/],
]

function parseText(user, text) {
  const amounts = [...text.replace(/\d{4}-\d{2}-\d{2}/g, '').matchAll(/\d+(?:\.\d+)?/g)]
  if (!amounts.length) return null
  const parsedAmount = amounts.length === 1 ? Number(amounts[0][0]) : null
  const matchedCategory = categoryWords.find(([, pattern]) => pattern.test(text))
  const category = visibleCategories(user).find((item) => item.id === matchedCategory?.[0])
  const type = category?.type ?? (/到账|收入|收到/.test(text) ? 1 : 2)
  const options = user.accounts.filter((item) => item.status === 1)
  const accountIds = options.filter((item) => text.includes(item.name) || (item.type === 4 && text.includes('微信')))
  const item = accountIds.length === 1 ? accountIds[0] : options.length === 1 && !accountIds.length ? options[0] : null
  const date = new Date()
  if (text.includes('昨天')) date.setDate(date.getDate() - 1)
  if (text.includes('前天')) date.setDate(date.getDate() - 2)
  return {
    type, amount: parsedAmount > 0 ? parsedAmount : null,
    accountId: item?.id ?? null, accountName: item?.name ?? null,
    categoryId: category?.id ?? null, categoryName: category?.name ?? null,
    billTime: text.match(/\d{4}-\d{2}-\d{2}/)?.[0] || localDate(date),
  }
}

function aiRequest(user, action, id, confirm, method, body, params) {
  if (action === 'parse' && method === 'post') {
    const text = body.text?.trim()
    if (!text) return fail('请输入记账描述')
    const parsed = parseText(user, text)
    const record = { id: nextId++, userId: user.info.id, requestText: text, parseResult: parsed ? JSON.stringify(parsed) : null, billId: null, status: parsed ? 1 : 2, createTime: localDateTime() }
    user.records.unshift(record)
    if (!parsed) return fail('没有识别到金额，请补充金额后再试')
    return ok({ recordId: record.id, parsed, needConfirm: true })
  }
  if (!id && method === 'get') return ok(page(user.records, params))
  const record = user.records.find((item) => item.id === id)
  if (!record) return fail('AI 记录不存在', 404)
  if (!confirm && method === 'get') return ok(record)
  if (record.status !== 1) return fail('此记录无法重复确认')
  const result = saveBill(user, { ...JSON.parse(record.parseResult), ...body.confirmedData })
  if (result.code !== 200) return result
  record.status = 3
  record.billId = result.data.id
  return ok({ billId: record.billId })
}

function authRequest(action, method, user, token, body) {
  if (action === 'register') {
    if (users.has(body.username)) return fail('用户名已存在', 409)
    if (!/^\w{3,20}$/.test(body.username) || !/^.{6,20}$/.test(body.password)) return fail('请输入有效的用户名和密码')
    const newUser = createUser(body.username, body.username)
    newUser.password = body.password
    return ok(newUser.info)
  }
  if (action === 'login') {
    const found = users.get(body.username)
    if (!found) return fail('账号不存在')
    if (!found.enabled) return fail('账号已停用')
    if (found.password !== body.password) return fail('密码错误')
    const value = Array.from(crypto.getRandomValues(new Uint32Array(4)), (part) => part.toString(16).padStart(8, '0')).join('')
    sessions.set(value, body.username)
    if (found === demo || found === admin) sessionStorage.setItem(demoTokenKey, body.username + ':' + value)
    return ok({ ...found.info, token: value })
  }
  if (!user?.enabled) return fail('登录已失效，请重新登录', 401)
  if (action === 'info' && method === 'get') return ok({ ...user.info })
  if (action === 'info' && method === 'put') {
    const { nickname, email, phone } = body
    Object.assign(user.info, { nickname, email, phone })
    return ok()
  }
  if (action === 'password' && method === 'put') {
    if (body.oldPassword !== user.password) return fail('原密码错误')
    if (!/^.{6,20}$/.test(body.newPassword)) return fail('请输入 6–20 位新密码')
    user.password = body.newPassword
    for (const [key, username] of sessions) {
      if (username === user.info.username) sessions.delete(key)
    }
    if (sessionStorage.getItem(demoTokenKey)?.endsWith(':' + token)) sessionStorage.removeItem(demoTokenKey)
    return ok()
  }
  return fail('接口不存在', 404)
}

function adminRequest(user, action, id, method, body, params) {
  if (user.info.role !== 'ADMIN') return fail('无权访问系统管理', 403)
  const allUsers = [...users.values()]
  if (action === 'overview') return ok({
    users: allUsers.length,
    enabledUsers: allUsers.filter((item) => item.enabled).length,
    bills: allUsers.reduce((total, item) => total + liveBills(item).length, 0),
    presets: presets.length,
  })
  if (action === 'users' && !id) {
    return ok(page(allUsers.map(({ info, enabled }) => ({ ...info, enabled })), params))
  }
  if (action === 'users' && id && method === 'put') {
    const item = allUsers.find(({ info }) => info.id === id && info.role !== 'ADMIN')
    if (!item) return fail('该账号无法修改')
    item.enabled = Boolean(body.enabled)
    return ok()
  }
  if (action === 'categories') return categoriesRequest(user, id, method, body, params, true)
  return fail('接口不存在', 404)
}

export function mockRequest(config, token) {
  const [, module, action, tail, extra] = config.url.split('/')
  const body = typeof config.data === 'string' ? JSON.parse(config.data) : config.data ?? {}
  const params = config.params ?? {}
  const method = config.method
  const user = users.get(sessions.get(token))
  const id = Number(action) || null
  if (module === 'auth') return authRequest(action, method, user, token, body)
  if (!user?.enabled) return fail('登录已失效，请重新登录', 401)
  if (module === 'accounts') return accountsRequest(user, id, method, body)
  if (module === 'categories') return categoriesRequest(user, id, method, body, params)
  if (module === 'bills') return billsRequest(user, action, id, method, body, params)
  if (module === 'budgets') return budgetsRequest(user, action, id, method, body, params)
  if (module === 'statistics') return statisticsRequest(user, action, params)
  if (module === 'ai') return aiRequest(user, action, Number(tail), extra === 'confirm', method, body, params)
  if (module === 'admin') return adminRequest(user, action, Number(tail), method, body, params)
  return fail('接口不存在', 404)
}
