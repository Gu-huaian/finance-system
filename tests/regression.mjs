// Run against the local QA database only. Creates a new test ledger per run.
import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'

const base = 'http://127.0.0.1:' + Number(process.argv[2] || process.env.FRONTEND_PORT || 5174) + '/api/'
const username = 'qa' + Date.now().toString().slice(-10)
const password = randomBytes(8).toString('hex')
const credentials = { username, password }
let token
async function request(method, path, body, expected = 200) {
  const response = await fetch(base + path, {
    method, body: JSON.stringify(body),
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) }
  })
  if (path.startsWith('bills/export')) {
    assert.equal(response.status, 200)
    return (await response.text()).trim().split(/\r?\n/).slice(1)
  }
  const {code,data,msg} = await response.json()
  assert.equal(code, expected, method + ' ' + path + ' ' + code + ' ' + msg)
  return data
}
const get = (p, code) => request('GET', p, undefined, code)
const post = (p,b,c) => request('POST',p,b,c)
const put = (p,b,c) => request('PUT',p,b,c)
const remove = (p,c) => request('DELETE',p,undefined,c)
const month = '2026-12'
const log = (id, ...details) => console.log('PASS', id, ...details)
await get('bills',401)
await post('auth/register',credentials)
await post('auth/register',credentials,409)
token = (await post('auth/login',credentials)).token
await get('admin/overview',403)
log('01',username)
const [cash] = await get('accounts')
const wallet = await post('accounts',{name:'微信',type:4,initialBalance:0})
const categories = await get('categories')
const food = categories.find(c=>c.name==='餐饮').id
const wage = categories.find(c=>c.name==='工资').id
const bill = {type:2,amount:80,billTime:'2026-12-13 12:00:00',accountId:cash.id,categoryId:food}
const income = {...bill,type:1,amount:1000,categoryId:wage}
const transfer = {type:3,accountId:cash.id,transferAccountId:wallet.id,billTime:bill.billTime,amount:100}
const balance = async (a,n) => assert.equal((await get('accounts/'+a.id)).balance,n)
const deposit = await post('bills',income)
await post('budgets',{month,budgetType:1,amount:100})
await post('bills',bill)
await balance(cash,920)
const progress = async () => (await get('budgets/progress?month='+month))[0]
assert.equal((await progress()).warned,true)
log('02',await progress())
const t = await post('bills',transfer)
await balance(cash,820)
await balance(wallet,100)
await remove('bills/'+deposit.id,400)
await balance(cash,820)
assert.equal((await get('bills/'+deposit.id)).amount,1000)
await put('bills/'+t.id,{amount:200})
await balance(cash,720)
await balance(wallet,200)
log('03')
async function checkEmpty(query) {
  assert.equal((await get('bills?'+query)).total,0)
  assert.equal((await get('bills/export?'+query)).length,0)
}
await put('bills/'+t.id,bill)
await checkEmpty('type=2&accountId='+wallet.id)
await put('bills/'+t.id,transfer)
await checkEmpty('type=3&categoryId='+food)
await remove('bills/'+t.id)
await balance(cash,920)
await balance(wallet,0)
log('04')
const edge = await post('accounts',{name:'边界账户',type:2,initialBalance:0})
const max = await post('bills',{...income,accountId:edge.id,amount:9999999999.99})
await post('bills',{...income,accountId:edge.id,amount:0.01},400)
await put('accounts/'+edge.id,{initialBalance:1},400)
await balance(edge,9999999999.99)
assert.equal((await get('bills?accountId='+edge.id)).total,1)
await remove('bills/'+max.id)
await remove('accounts/'+edge.id)
log('05')
for (const amount of [0,-1,0.001,10000000000]) await post('bills',{...bill,amount},400)
for (const billTime of ['2026-02-30','2026-02-30 12:12:12']) await post('bills',{...bill,billTime},400)
await balance(cash,920)
log('06')
const cat = await post('categories',{name:'分类验证',type:2})
const item = await post('bills',{...bill,categoryId:cat.id})
await put('categories/'+cat.id,{type:1},409)
await put('bills/'+item.id,{remark:'备注测试'})
await remove('bills/'+item.id)
log('07')
const budget = await post('budgets',{month,budgetType:2,categoryId:cat.id,amount:100})
await remove('categories/'+cat.id,409)
await remove('budgets/'+budget.id)
await remove('categories/'+cat.id)
log('08')
const parse = text=>post('ai/parse',{text})
for (const text of ['今天微信收款100元','现金收款200元','支付宝收款50元']) assert.equal((await parse(text)).parsed.type,1)
log('09')
for (const text of ['2026-02-30 午饭25元','2月30日午饭25元','从现金转账100元到微信']) {
  const r = await parse(text)
  assert.equal(r.needConfirm,false)
  assert.ok(r.hint)
  log('10',r.hint)
}
const parsed = (await parse('12月15日午饭1,200元')).parsed
assert.equal(parsed.amount,1200)
assert.ok(parsed.billTime.endsWith('-12-15'))
log('11',parsed)
const draft = await parse('2026-12-15 现金午饭25元')
const path = 'ai/records/'+draft.recordId
const confirmed = await post(path+'/confirm',{})
await post(path+'/confirm',{},400)
assert.equal((await get(path)).billId,confirmed.billId)
await balance(cash,895)
assert.equal((await progress()).isOverBudget,true)
const summary = await get('statistics/summary?month='+month)
assert.equal(summary.expense,105)
assert.equal(summary.income,1000)
assert.equal(summary.balance,895)
log('12',confirmed,summary)

