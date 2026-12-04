import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'finance_token'

// ============================================================
// ★★★ 临时 Mock 层（开发模式专用）★★★
// 后端接口就绪后：删除「本注释」到「// ★ 临时 mock 结束」之间全部代码，
// 同时删除下方请求拦截器中的 mock 拦截段（有单独标注）。
// 页面代码与 api/*.js 无需任何改动即可对接真实后端。
// 注意：mock 字段名严格对齐「接口设计文档.md」，仅按文档造数据。
// ============================================================
const enableMock = import.meta.env.DEV

let categorySeq = 100
const mockCategories = [
  { id: 1, userId: 0, name: '餐饮', type: 2, icon: 'food', sortOrder: 1 },
  { id: 2, userId: 0, name: '交通', type: 2, icon: 'van', sortOrder: 2 },
  { id: 3, userId: 0, name: '购物', type: 2, icon: 'shopping', sortOrder: 3 },
  { id: 4, userId: 0, name: '娱乐', type: 2, icon: 'game', sortOrder: 4 },
  { id: 5, userId: 0, name: '工资', type: 1, icon: 'money', sortOrder: 1 },
  { id: 6, userId: 0, name: '兼职', type: 1, icon: 'briefcase', sortOrder: 2 },
  { id: 7, userId: 0, name: '理财收益', type: 1, icon: 'trend', sortOrder: 3 },
  { id: 8, userId: 1, name: '宠物', type: 2, icon: 'pet', sortOrder: 5 },
]

function mockOk(data) {
  return { code: 200, msg: 'success', data }
}

function mockFail(msg, code = 400) {
  return { code, msg, data: null }
}

function mockLogin(body) {
  const username = (body && body.username) || '演示用户'
  return mockOk({
    id: 1,
    username,
    nickname: username,
    avatar: null,
    token: 'mock-token-' + Date.now(),
  })
}

let accountSeq = 100
const mockAccounts = [
  {
    id: 1,
    name: '现金',
    type: 1,
    initialBalance: 500.0,
    balance: 500.0,
    currency: 'CNY',
    remark: '日常现金',
    status: 1,
  },
  {
    id: 2,
    name: '工资卡',
    type: 2,
    initialBalance: 8000.0,
    balance: 8600.5,
    currency: 'CNY',
    remark: '招商银行',
    status: 1,
  },
  {
    id: 3,
    name: '支付宝',
    type: 3,
    initialBalance: 1000.0,
    balance: 1000.0,
    currency: 'CNY',
    remark: '日常开销',
    status: 1,
  },
  {
    id: 11,
    name: '停用账户示例',
    type: 5,
    initialBalance: 0,
    balance: 0,
    currency: 'CNY',
    remark: '已停用',
    status: 0,
  },
]

// 计算待更新的账户集合：删除时若有余额或存在账单则改为停用
// ---- 账单 mock（核心模块）----
let billSeq = 1100
const mockBills = [
  {
    id: 1001, userId: 1, accountId: 1, accountName: '现金',
    transferAccountId: null, transferAccountName: null,
    categoryId: 1, categoryName: '餐饮', type: 2, amount: 25.0,
    billTime: '2026-12-04 12:30:00', remark: '午饭',
    createTime: '2026-12-04 12:31:00', updateTime: '2026-12-04 12:31:00',
  },
  {
    id: 1002, userId: 1, accountId: 2, accountName: '工资卡',
    transferAccountId: null, transferAccountName: null,
    categoryId: 5, categoryName: '工资', type: 1, amount: 8000.0,
    billTime: '2026-12-01 09:00:00', remark: '12 月工资',
    createTime: '2026-12-01 09:05:00', updateTime: '2026-12-01 09:05:00',
  },
  {
    id: 1003, userId: 1, accountId: 3, accountName: '支付宝',
    transferAccountId: null, transferAccountName: null,
    categoryId: 3, categoryName: '购物', type: 2, amount: 199.9,
    billTime: '2026-12-02 20:15:00', remark: '双十二卫衣',
    createTime: '2026-12-02 20:16:00', updateTime: '2026-12-02 20:16:00',
  },
  {
    id: 1004, userId: 1, accountId: 1, accountName: '现金',
    transferAccountId: 3, transferAccountName: '支付宝',
    categoryId: null, categoryName: null, type: 3, amount: 500.0,
    billTime: '2026-12-03 10:00:00', remark: '转到支付宝',
    createTime: '2026-12-03 10:01:00', updateTime: '2026-12-03 10:01:00',
  },
  {
    id: 1005, userId: 1, accountId: 2, accountName: '工资卡',
    transferAccountId: null, transferAccountName: null,
    categoryId: 7, categoryName: '理财收益', type: 1, amount: 600.5,
    billTime: '2026-12-05 15:00:00', remark: '基金分红',
    createTime: '2026-12-05 15:02:00', updateTime: '2026-12-05 15:02:00',
  },
  {
    id: 1006, userId: 1, accountId: 3, accountName: '支付宝',
    transferAccountId: null, transferAccountName: null,
    categoryId: 2, categoryName: '交通', type: 2, amount: 12.0,
    billTime: '2026-12-06 08:40:00', remark: '地铁',
    createTime: '2026-12-06 08:41:00', updateTime: '2026-12-06 08:41:00',
  },
  {
    id: 1007, userId: 1, accountId: 1, accountName: '现金',
    transferAccountId: null, transferAccountName: null,
    categoryId: 4, categoryName: '娱乐', type: 2, amount: 88.0,
    billTime: '2026-12-07 21:30:00', remark: '电影',
    createTime: '2026-12-07 21:32:00', updateTime: '2026-12-07 21:32:00',
  },
]

// 调整账户余额：type 1 收入入账 +amount；2 支出出账 -amount；3 转账
// 转出账户 -amount、转入账户 +amount；delta 为 1/2 时作用于 account，3 时作用于 account-、transferAccount+
function applyBalanceChange(bill, reverse) {
  const sign = reverse ? -1 : 1
  const account = mockAccounts.find((a) => a.id === bill.accountId)
  const transfer = bill.transferAccountId
    ? mockAccounts.find((a) => a.id === bill.transferAccountId)
    : null
  if (bill.type === 1 && account) {
    account.balance += sign * Number(bill.amount)
  } else if (bill.type === 2 && account) {
    account.balance -= sign * Number(bill.amount)
  } else if (bill.type === 3 && account && transfer) {
    account.balance -= sign * Number(bill.amount)
    transfer.balance += sign * Number(bill.amount)
  }
}

function accountNameOf(id) {
  const a = mockAccounts.find((x) => x.id === id)
  return a ? a.name : ''
}

function categoryNameOf(id) {
  const c = mockCategories.find((x) => x.id === id)
  return c ? c.name : ''
}

// ---- 预算 mock ----
let budgetSeq = 100
const mockBudgets = [
  {
    id: 1, userId: 1, categoryId: null, budgetType: 1,
    amount: 3000.0, month: '2026-12', warnThreshold: 80.0, status: 1,
  },
  {
    id: 2, userId: 1, categoryId: 1, budgetType: 2,
    amount: 800.0, month: '2026-12', warnThreshold: 80.0, status: 1,
  },
  {
    id: 3, userId: 1, categoryId: 3, budgetType: 2,
    amount: 500.0, month: '2026-12', warnThreshold: 90.0, status: 1,
  },
]

// 当月某分类支出合计（type=2 支出）
function monthSpent(categoryId, month) {
  return mockBills
    .filter(
      (b) =>
        b.type === 2 &&
        (categoryId == null || b.categoryId === categoryId) &&
        b.billTime.slice(0, 7) === month
    )
    .reduce((sum, b) => sum + Number(b.amount), 0)
}

// ---- 统计 mock（基于 mockBills 动态计算，口径同文档：仅计 type=1/2，转账不计）----
function mockMonthIncome(month) {
  return mockBills
    .filter((b) => b.type === 1 && b.billTime.slice(0, 7) === month)
    .reduce((s, b) => s + Number(b.amount), 0)
}

function mockMonthExpense(month) {
  return mockBills
    .filter((b) => b.type === 2 && b.billTime.slice(0, 7) === month)
    .reduce((s, b) => s + Number(b.amount), 0)
}

// ---- AI 记账 mock ----
let aiSeq = 600
const mockAiRecords = [
  {
    id: 501,
    userId: 1,
    requestText: '昨天午饭花了25元，用现金付的',
    parseResult: JSON.stringify({
      type: 2,
      accountId: 1,
      categoryId: 1,
      amount: 25.0,
      billTime: '2026-12-03',
    }),
    billId: 1001,
    status: 2,
    createTime: '2026-12-04 12:00:00',
  },
  {
    id: 502,
    userId: 1,
    requestText: '双十二买衣服花了199.9，支付宝付的',
    parseResult: JSON.stringify({
      type: 2,
      accountId: 3,
      categoryId: 3,
      amount: 199.9,
      billTime: '2026-12-02',
    }),
    billId: 1003,
    status: 3,
    createTime: '2026-12-02 20:18:00',
  },
]

// 简单关键词解析（模拟后端 AI 解析，够演示用）
function mockParseText(text) {
  const t = text || ''
  const amountMatch = t.match(/(\d+(?:\.\d+)?)/)
  const amount = Math.max(0.01, Number(amountMatch ? amountMatch[1] : 0))
  // 收入 or 支出
  const incomeWords = ['工资', '收入', '发了', '赚', '收款', '红包', '奖金', '兼职']
  const type = incomeWords.some((w) => t.includes(w)) ? 1 : 2
  // 账户
  let accountId = 1
  if (t.includes('支付宝')) accountId = 3
  else if (t.includes('工资卡') || t.includes('银行')) accountId = 2
  else if (t.includes('现金')) accountId = 1
  else if (t.includes('微信')) accountId = 4
  const account = mockAccounts.find((a) => a.id === accountId)
    || mockAccounts[0]
  // 分类
  let categoryId = type === 1 ? 5 : 1
  const categoryWords = [
    ['餐饮', ['饭', '餐', '吃', '食堂', '早餐', '午餐', '晚餐']],
    ['交通', ['地铁', '公交', '打车', '出租车', '高铁', '加油']],
    ['购物', ['衣服', '买', '购物', '超市', '淘宝', '京东', '双十二']],
    ['娱乐', ['电影', '游戏', '娱乐', '演唱会', 'ktv']],
    ['宠物', ['宠物', '猫', '狗', '粮']],
    ['工资', ['工资']],
    ['兼职', ['兼职']],
    ['理财收益', ['理财', '基金', '分红', '利息']],
  ]
  for (const [name, words] of categoryWords) {
    if (words.some((w) => t.includes(w))) {
      const c = mockCategories.find((x) => x.name === name)
      if (c) {
        categoryId = c.id
        break
      }
    }
  }
  // 时间
  let billTime = new Date().toISOString().slice(0, 10)
  if (t.includes('昨天')) {
    const d = new Date()
    d.setDate(d.getDate() - 1)
    billTime = d.toISOString().slice(0, 10)
  } else if (t.includes('前天')) {
    const d = new Date()
    d.setDate(d.getDate() - 2)
    billTime = d.toISOString().slice(0, 10)
  }
  const category = mockCategories.find((c) => c.id === categoryId)
  return {
    type,
    accountId: account.id,
    accountName: account.name,
    categoryId: category ? category.id : null,
    categoryName: category ? category.name : '',
    amount,
    billTime,
  }
}

function mockAiService(url, method, body, params) {
  if (url === '/ai/parse' && method === 'post') {
    const text = (body && body.text) || ''
    if (!text.trim()) return mockFail('请输入文字描述')
    const parsed = mockParseText(text)
    const id = aiSeq++
    const record = {
      id,
      userId: 1,
      requestText: text,
      parseResult: JSON.stringify(parsed),
      billId: null,
      status: text.length > 10 ? 1 : 1,
      createTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
    }
    mockAiRecords.unshift(record)
    return mockOk({ recordId: id, parsed, needConfirm: true })
  }
  if (url === '/ai/records' && method === 'get') {
    const p = params || {}
    const current = Number(p.current || 1)
    const size = Number(p.size || 10)
    const total = mockAiRecords.length
    const records = mockAiRecords.slice((current - 1) * size, current * size)
    return mockOk({ total, records })
  }
  const confirmMatch = url.match(/^\/ai\/records\/(\d+)\/confirm$/)
  if (confirmMatch && method === 'post') {
    const id = Number(confirmMatch[1])
    const record = mockAiRecords.find((r) => r.id === id)
    if (!record) return mockFail('AI 记录不存在', 404)
    const parsed = JSON.parse(record.parseResult)
    const confirmed = (body && body.confirmedData) || {}
    const billData = { ...parsed, ...confirmed }
    // 生成账单并入账
    const billId = billSeq++
    const billItem = {
      id: billId,
      userId: 1,
      accountId: billData.accountId,
      accountName: accountNameOf(billData.accountId),
      transferAccountId: null,
      transferAccountName: null,
      categoryId: billData.categoryId || null,
      categoryName: billData.categoryId ? categoryNameOf(billData.categoryId) : null,
      type: billData.type,
      amount: billData.amount,
      billTime: billData.billTime,
      remark: billData.remark || null,
      createTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
      updateTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
    }
    mockBills.push(billItem)
    applyBalanceChange(billItem, false)
    record.billId = billId
    record.status = 3
    return mockOk({ billId })
  }
  const m = url.match(/^\/ai\/records\/(\d+)$/)
  if (m && method === 'get') {
    const id = Number(m[1])
    const record = mockAiRecords.find((r) => r.id === id)
    if (!record) return mockFail('AI 记录不存在', 404)
    return mockOk(record)
  }
  return null
}

function mockStaticsService(url, method, body, params) {
  const p = params || {}
  if (url === '/statistics/summary') {
    const month = p.month || '2026-12'
    const income = mockMonthIncome(month)
    const expense = mockMonthExpense(month)
    return mockOk({
      month,
      income: Number(income.toFixed(2)),
      expense: Number(expense.toFixed(2)),
      balance: Number((income - expense).toFixed(2)),
    })
  }
  if (url === '/statistics/trend') {
    const monthsCount = Math.min(Number(p.months || 6), 12)
    // 最近 N 个自然月
    const months = []
    const nowY = 2026
    const nowM = 12
    for (let i = monthsCount - 1; i >= 0; i--) {
      let yy = nowY
      let mm = nowM - i
      while (mm <= 0) {
        mm += 12
        yy--
      }
      months.push(`${yy}-${String(mm).padStart(2, '0')}`)
    }
    const income = months.map((m) => Number(mockMonthIncome(m).toFixed(2)))
    const expense = months.map((m) => Number(mockMonthExpense(m).toFixed(2)))
    return mockOk({ months, income, expense })
  }
  if (url === '/statistics/category') {
    const month = p.month || '2026-12'
    const type = p.type ? Number(p.type) : 2
    const categoryArr = mockCategories.filter((c) => c.type === type)
    const mapped = categoryArr
      .map((c) => {
        const amount = mockBills
          .filter(
            (b) =>
              b.categoryId === c.id &&
              b.type === type &&
              b.billTime.slice(0, 7) === month
          )
          .reduce((s, b) => s + Number(b.amount), 0)
        return { categoryId: c.id, categoryName: c.name, amount: Number(amount.toFixed(2)) }
      })
      .filter((x) => x.amount > 0)
      .sort((a, b) => b.amount - a.amount)
    const total = mapped.reduce((s, x) => s + x.amount, 0)
    return mockOk(
      mapped.map((x) => ({
        ...x,
        percent: total > 0 ? Number((x.amount / total).toFixed(2)) : 0,
      }))
    )
  }
  return null
}

function mockBudgetsService(url, method, body, params) {
  // 注意：/progress 必须在 /{id} 前匹配
  if (url === '/budgets/progress' && method === 'get') {
    const month = (params && params.month) || '2026-12'
    const list = mockBudgets
      .filter((b) => b.month === month && b.status === 1)
      .map((b) => {
        const used =
          b.budgetType === 1
            ? monthSpent(null, month)
            : monthSpent(b.categoryId, month)
        const amount = Number(b.amount || 0)
        const progress = amount > 0 ? Number(((used / amount) * 100).toFixed(2)) : 0
        return {
          budgetId: b.id,
          budgetType: b.budgetType,
          categoryId: b.categoryId,
          amount,
          used,
          progress,
          warnThreshold: b.warnThreshold,
          isOverBudget: used > amount,
          warned: progress >= b.warnThreshold && used <= amount,
        }
      })
    return mockOk(list)
  }
  if (url === '/budgets' && method === 'get') {
    const month = params && params.month
    let list = mockBudgets
    if (month) list = list.filter((b) => b.month === month)
    return mockOk(list)
  }
  if (url === '/budgets' && method === 'post') {
    const id = budgetSeq++
    const item = {
      id,
      userId: 1,
      categoryId: body.categoryId || null,
      budgetType: body.budgetType,
      amount: body.amount,
      month: body.month,
      warnThreshold: body.warnThreshold == null ? 80.0 : body.warnThreshold,
      status: 1,
    }
    mockBudgets.push(item)
    return mockOk({
      id: item.id, budgetType: item.budgetType,
      categoryId: item.categoryId, amount: item.amount, month: item.month,
    })
  }
  const m = url.match(/^\/budgets\/(\d+)$/)
  if (m) {
    const id = Number(m[1])
    const idx = mockBudgets.findIndex((b) => b.id === id)
    if (idx === -1) return mockFail('预算不存在', 404)
    if (method === 'get') return mockOk(mockBudgets[idx])
    if (method === 'put') {
      mockBudgets[idx] = { ...mockBudgets[idx], ...body }
      return mockOk(null)
    }
    if (method === 'delete') {
      mockBudgets.splice(idx, 1)
      return mockOk(null)
    }
  }
  return null
}

function mockBillsService(url, method, body, params) {
  // 导出 mock 环境走前端本地生成，见页面，这里回 null 发真实请求（会 404，可忽略）
  if (url === '/bills/export') return null
  if (url === '/bills' && method === 'get') {
    const p = params || {}
    const current = Number(p.current || 1)
    const size = Number(p.size || 10)
    let list = mockBills.slice()
    if (p.type) list = list.filter((b) => b.type === Number(p.type))
    if (p.accountId) list = list.filter((b) => b.accountId === Number(p.accountId))
    if (p.categoryId) list = list.filter((b) => b.categoryId === Number(p.categoryId))
    if (p.startTime) list = list.filter((b) => b.billTime.slice(0, 10) >= p.startTime)
    if (p.endTime) list = list.filter((b) => b.billTime.slice(0, 10) <= p.endTime)
    if (p.keyword) {
      const kw = String(p.keyword)
      list = list.filter((b) => (b.remark || '').includes(kw))
    }
    // 最新在前
    list.sort((a, b) => b.billTime.localeCompare(a.billTime))
    const total = list.length
    const records = list.slice((current - 1) * size, current * size)
    return mockOk({ total, records })
  }
  if (url === '/bills' && method === 'post') {
    const id = billSeq++
    const item = {
      id,
      userId: 1,
      accountId: body.accountId,
      accountName: accountNameOf(body.accountId),
      transferAccountId: body.transferAccountId || null,
      transferAccountName: body.transferAccountId
        ? accountNameOf(body.transferAccountId)
        : null,
      categoryId: body.categoryId || null,
      categoryName: body.categoryId ? categoryNameOf(body.categoryId) : null,
      type: body.type,
      amount: body.amount,
      billTime: body.billTime || new Date().toISOString().slice(0, 19).replace('T', ' '),
      remark: body.remark || null,
      createTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
      updateTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
    }
    mockBills.push(item)
    applyBalanceChange(item, false)
    return mockOk({
      id: item.id, type: item.type, accountId: item.accountId,
      categoryId: item.categoryId, amount: item.amount, billTime: item.billTime,
    })
  }
  const m = url.match(/^\/bills\/(\d+)$/)
  if (m) {
    const id = Number(m[1])
    const idx = mockBills.findIndex((b) => b.id === id)
    if (idx === -1) return mockFail('账单不存在', 404)
    if (method === 'get') return mockOk(mockBills[idx])
    if (method === 'put') {
      mockBills[idx] = { ...mockBills[idx], ...body }
      mockBills[idx].updateTime = new Date().toISOString().slice(0, 19).replace('T', ' ')
      if (body.accountId) {
        mockBills[idx].accountName = accountNameOf(body.accountId)
      }
      if (body.transferAccountId) {
        mockBills[idx].transferAccountName = accountNameOf(body.transferAccountId)
      }
      if (body.categoryId) {
        mockBills[idx].categoryName = categoryNameOf(body.categoryId)
      } else if (body.categoryId === null || body.categoryId === undefined) {
        mockBills[idx].categoryId = null
        mockBills[idx].categoryName = null
      }
      return mockOk(null)
    }
    if (method === 'delete') {
      applyBalanceChange(mockBills[idx], true)
      mockBills.splice(idx, 1)
      return mockOk(null)
    }
  }
  return null
}

function mockAccountsService(url, method, body, params) {
  if (url === '/accounts' && method === 'get') {
    return mockOk(mockAccounts.map((a) => ({
      id: a.id,
      name: a.name,
      type: a.type,
      balance: a.balance,
      currency: a.currency,
    })))
  }
  if (url === '/accounts' && method === 'post') {
    const id = accountSeq++
    const item = {
      id,
      name: body.name,
      type: body.type,
      initialBalance: body.initialBalance || 0,
      balance: body.initialBalance || 0,
      currency: body.currency || 'CNY',
      remark: body.remark || null,
      status: 1,
    }
    mockAccounts.push(item)
    return mockOk({
      id: item.id,
      name: item.name,
      type: item.type,
      balance: item.balance,
      currency: item.currency,
    })
  }
  const m = url.match(/^\/accounts\/(\d+)$/)
  if (m) {
    const id = Number(m[1])
    const idx = mockAccounts.findIndex((a) => a.id === id)
    if (idx === -1) return mockFail('账户不存在', 404)
    if (method === 'get') return mockOk(mockAccounts[idx])
    if (method === 'put') {
      mockAccounts[idx] = { ...mockAccounts[idx], ...body }
      return mockOk(null)
    }
    if (method === 'delete') {
      if (mockAccounts[idx].balance !== 0 || mockAccounts[idx].status === 1) {
        mockAccounts[idx].status = 0
        return mockOk(null)
      }
      mockAccounts.splice(idx, 1)
      return mockOk(null)
    }
  }
  return null
}

function mockCategoriesService(url, method, body, params) {
  if (url === '/categories' && method === 'get') {
    const type = params && params.type
    let list = mockCategories
    if (type) list = list.filter((c) => c.type === Number(type))
    return mockOk(list)
  }
  if (url === '/categories' && method === 'post') {
    const id = categorySeq++
    const item = { id, userId: 1, ...body }
    mockCategories.push(item)
    return mockOk(item)
  }
  const m = url.match(/^\/categories\/(\d+)$/)
  if (m) {
    const id = Number(m[1])
    const idx = mockCategories.findIndex((c) => c.id === id)
    if (idx === -1) return mockFail('分类不存在', 404)
    if (method === 'get') return mockOk(mockCategories[idx])
    if (method === 'put') {
      mockCategories[idx] = { ...mockCategories[idx], ...body }
      return mockOk(null)
    }
    if (method === 'delete') {
      if (id === 3) return mockFail('该分类下存在账单，无法删除')
      mockCategories.splice(idx, 1)
      return mockOk(null)
    }
  }
  return null // 返回 null 表示该接口不走 mock，发真实请求
}

function mockHandle(config) {
  const method = (config.method || 'get').toLowerCase()
  const url = config.url || ''
  if (url === '/auth/login' && method === 'post') return mockLogin(config.data)
  const aiResp = mockAiService(url, method, config.data, config.params)
  if (aiResp) return aiResp
  const staticsResp = mockStaticsService(url, method, config.data, config.params)
  if (staticsResp) return staticsResp
  const billResp = mockBillsService(url, method, config.data, config.params)
  if (billResp) return billResp
  const budgetResp = mockBudgetsService(url, method, config.data, config.params)
  if (budgetResp) return budgetResp
  const accountResp = mockAccountsService(url, method, config.data, config.params)
  if (accountResp) return accountResp
  return mockCategoriesService(url, method, config.data, config.params)
}
// ★ 临时 mock 结束

const service = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

// 请求拦截器：自动携带 Token
service.interceptors.request.use(
  (config) => {
    // ★ 临时 mock 拦截段开始（后端就绪后与文件顶部 mock 层一同删除）
    if (enableMock) {
      const resp = mockHandle(config)
      if (resp) {
        config.adapter = async (cfg) => ({
          data: resp,
          status: 200,
          statusText: 'OK',
          headers: {},
          config: cfg,
        })
      }
    }
    // ★ 临时 mock 拦截段结束（删到此行为止）
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一解包 code/msg/data
service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code === 200) {
      return res.data
    }
    if (res.code === 401) {
      clearToken()
      ElMessage.error(res.msg || '登录已失效，请重新登录')
      window.location.href = '/login'
      return Promise.reject(new Error(res.msg || '登录已失效'))
    }
    ElMessage.error(res.msg || '请求失败')
    return Promise.reject(new Error(res.msg || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      clearToken()
      ElMessage.error('登录已失效，请重新登录')
      window.location.href = '/login'
    } else {
      ElMessage.error(error.response?.data?.msg || error.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

export default service