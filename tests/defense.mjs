// 只注册新账号。默认完整排练，--prepare 用户名 只准备起点，不执行现场操作。
import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'
const prepare = process.argv[2] === '--prepare'
const username = prepare ? process.argv[3] : 'qa' + Date.now().toString().slice(-10)
const password = prepare ? process.env.DEMO_PASSWORD || 'show123456' : randomBytes(9).toString('hex')
assert.ok(username, '请指定新用户名')
let token
async function api(path, body, method = body ? 'POST' : 'GET', expected = 200) {
  const response = await fetch('http://127.0.0.1:'+Number(process.env.FRONTEND_PORT || 5174)+'/api/'+path,{
    method, body:JSON.stringify(body),
    headers:{'Content-Type':'application/json',...(token ? {Authorization:'Bearer '+token} : {})}
  })
  const r=await response.json()
  assert.equal(r.code,expected,method+' '+path+' '+r.msg)
  return r.data
}
async function main() {
  const now = new Date()
  const ym = offset => {
    const date = new Date(now.getFullYear(),now.getMonth()-offset,1)
    return date.getFullYear()+'-'+String(date.getMonth()+1).padStart(2,'0')
  }
  const month=ym(0)
  const billTime=month+'-'+String(now.getDate()).padStart(2,'0')
  await api('auth/register',{username,password,nickname:'答辩演示账本'})
  token=(await api('auth/login',{username,password})).token
  const [cash]=await api('accounts')
  assert.equal(cash.name,'现金')
  await api('accounts/'+cash.id,{initialBalance:500},'PUT')
  const wx=await api('accounts',{type:4,name:'微信',initialBalance:300})
  const bank=await api('accounts',{type:2,name:'银行卡',initialBalance:2000})
  const categories=await api('categories')
  const cat=name=>categories.find(c=>c.name===name).id
  const food=cat('餐饮')
  for(let i=5;i>=1;i--){
    const base={accountId:bank.id,billTime:ym(i)+'-10'}
    await api('bills',{...base,type:1,amount:2000+i*110,categoryId:cat('工资'),remark:'实习工资'})
    await api('bills',{...base,type:2,amount:500+i*35,categoryId:food,remark:'当月餐费'})
    await api('bills',{...base,type:2,amount:100+i*12,categoryId:cat('交通'),remark:'通勤'})
  }
  await api('budgets',{month,budgetType:1,amount:30,warnThreshold:80})
  await api('budgets',{month,budgetType:2,categoryId:food,amount:20,warnThreshold:80})
  const pair=async()=> (await api('accounts')).filter(a=>[cash.id,wx.id].includes(a.id)).map(a=>a.balance)
  assert.deepEqual(await pair(),[500,300])
  const summary=()=>api('statistics/summary?month='+month)
  assert.equal((await summary()).expense,0)
  assert.equal((await api('budgets/progress?month='+month)).length,2)
  console.log('READY',username,month,await pair())
  if (prepare) return

  const expense={type:2,accountId:cash.id,billTime,amount:25,categoryId:food,remark:'美团外卖'}
  await api('bills',expense)
  assert.deepEqual(await pair(),[475,300])
  const before=await summary()
  assert.equal(before.expense,25)
  await api('bills',{type:3,accountId:cash.id,transferAccountId:wx.id,billTime,amount:100})
  assert.deepEqual(await pair(),[375,400])
  assert.deepEqual(await summary(),before)
  console.log('PASS 05',await pair(),before)
  const parse=text=>api('ai/parse',{text})
  const r=await parse('今天微信收款100元')
  assert.deepEqual([r.parsed.type,r.parsed.amount,r.parsed.accountId],[1,100,wx.id])
  await api('ai/records/'+r.recordId+'/confirm',{confirmedData:{accountId:cash.id}})
  assert.deepEqual(await pair(),[475,400])
  const lunch=await parse('12月15日午饭1,200元')
  assert.equal(lunch.parsed.amount,1200)
  assert.ok(lunch.parsed.billTime.endsWith('-12-15'))
  for(const text of ['2月30日午饭25元','午饭花了']){
    const bad=await parse(text)
    assert.ok(!bad.needConfirm && bad.hint)
    console.log(bad.hint)
  }
  for(const [f,n] of [['posted',1],['draft',1],['failed',2]]){
    const list=await api('ai/records?filter='+f)
    assert.equal(list.total,n)
    if(f==='posted') assert.equal(JSON.parse(list.records[0].parseResult).accountName,'现金')
    if(f==='failed') for(const row of list.records) assert.ok(JSON.parse(row.parseResult).hint)
  }
  console.log('PASS 06')
  const budgets=await api('budgets/progress?month='+month)
  assert.ok(budgets.find(b=>b.budgetType===1).warned)
  const dining=budgets.find(b=>b.categoryId===food)
  assert.ok(dining.isOverBudget && dining.used-dining.amount===5)
  const trend=await api('statistics/trend?months=6')
  assert.equal(trend.income.length,6)
  assert.equal(trend.income.at(-1),100)
  assert.equal(trend.expense.at(-1),25)
  assert.equal((await api('statistics/category?month='+month))[0].amount,25)
  assert.equal((await api('statistics/summary?month='+ym(1))).expense,647)
  console.log('PASS 07',await summary(),trend)
  const total=async()=> (await api('accounts')).reduce((s,a)=>s+a.balance,0)
  const initial=await total()
  const path='accounts/'+wx.id
  await api(path,{status:0},'PUT')
  assert.equal((await api(path)).status,0)
  assert.equal(await total(),initial)
  await api('bills',{...expense,accountId:wx.id},'POST',400)
  await api(path,{status:1},'PUT')
  assert.equal((await api(path)).status,1)
  await api(path,undefined,'DELETE')
  assert.equal(await total(),initial-400)
  await api(path,undefined,'GET',404)
  await api(path,{status:1},'PUT',404)
  await api('bills',{...expense,accountId:wx.id},'POST',400)
  assert.equal((await api('bills?type=3')).records[0].transferAccountName,'微信')
  assert.equal((await summary()).expense,25)
  await api('accounts/'+cash.id,{status:0},'PUT')
  await api('accounts/'+cash.id,undefined,'DELETE')
  assert.equal(await total(),initial-875)
  console.log('PASS 账户停用、启用、删除和历史转账',initial,await total())
}

await main()
