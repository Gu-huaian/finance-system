// 只向本次新注册的演示账户写入样例。已有账号只读核对。
import assert from 'node:assert/strict'
const username = process.env.SHOW_USER || 'show1'
const password = process.env.SHOW_PASSWORD || 'show123456'
const port = Number(process.env.FRONTEND_PORT || 5174)
let token
async function api(path, data) {
  const response = await fetch('http://127.0.0.1:'+port+'/api/'+path, {
    method:data?'POST':'GET',
    headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},
    body:JSON.stringify(data)
  })
  const r=await response.json()
  if (path === 'auth/register' && r.code === 409) return false
  assert.equal(r.code,200,path+' '+r.msg)
  return r.data
}
async function main() {
  const registered = await api('auth/register',{username,password,nickname:'小禾的演示账本'})
  token=(await api('auth/login',{username,password})).token
  if (registered === false) {
    const posted = (await api('ai/records?filter=posted')).total
    const bills = (await api('bills')).total
    console.log('已有账户，保留全部数据。AI 已入账', posted, '账单', bills)
    if (posted < 96 || bills < 97) {
      console.warn('现有数据少于样例数量。需要完整演示时，请指定新的 SHOW_USER，避免覆盖。')
    }
    return
  }
  const wallet={}
  for(const [name,type,initialBalance] of [['银行卡',2,1500],['支付宝',3,2600],['微信',4,3000]]){
    wallet[name]=(await api('accounts',{name,type,initialBalance})).id
  }
  const cats=await api('categories')
  const category=name=>cats.find(c=>c.name===name).id
  const now = process.env.SHOW_DATE ? new Date(process.env.SHOW_DATE+'T12:00:00') : new Date()
  assert(!Number.isNaN(now.valueOf()), 'SHOW_DATE 日期格式应为 yyyy-MM-dd')
  const pad=n=>String(n).padStart(2,'0')
  const current=now.getFullYear()+'-'+pad(now.getMonth()+1)
  let count=0
  for(let offset=5;offset>=0;offset--){
    const date=new Date(now.getFullYear(),now.getMonth()-offset,1)
    const month=date.getFullYear()+'-'+pad(date.getMonth()+1)
    if (!offset) await api('bills',{type:3,accountId:wallet['银行卡'],transferAccountId:wallet['支付宝'],amount:1000,billTime:month+'-01',remark:'月初生活费转入支付宝'})
    const entries=[
      [1,'银行卡','实习工资',[3200,3100,2900,3200,2800,2600][offset],'工资'],
      [2,'银行卡','合租房租',980,'居住'],
      [3,'支付宝','地铁充值',offset?80:50,'交通'],
      [4,'微信','食堂午饭',18.5+offset,'餐饮'],
      [5,'支付宝','超市购物',[86.9,155,92,123,62,89][offset],'购物'],
      [6,'微信','同学聚餐',[118,65,96,38,135,55][offset],'餐饮'],
      [7,'银行卡','兼职收入',[560,320,600,450,250,800][offset],'兼职'],
      [8,'支付宝','教育书籍',68+offset*6,'教育'],
      [9,'微信','周末电影',39.9,'娱乐'],
      [10,'银行卡','水电费',72+offset*8,'居住'],
      [11,'微信','校园咖啡',16.8,'餐饮'],
      [12,'支付宝','网购衣服',[169,79,299,132,98,159][offset],'购物'],
      [13,'银行卡','项目奖金',[350,620,180,230,700,150][offset],'奖金'],
      [14,'微信','晚餐',36+offset,'餐饮'],
      [15,'支付宝','打车回校',23.6+offset,'交通'],
      [16,'微信','午餐',24.5,'餐饮']
    ]
    let income=0,expense=0
    for(const [day,name,remark,amount,cat] of entries){
      // 月初同一天可有多笔，始终生成 16 笔且不使用未来日期。
      const actualDay = offset ? day : Math.ceil(day * Math.min(16,now.getDate()) / 16)
      const billTime=month+'-'+pad(actualDay)
      const text=+month.slice(-2)+'月'+actualDay+'日'+name+remark+amount+'元'
      const r=await api('ai/parse',{text: date.getFullYear()===new Date().getFullYear()?text:billTime+name+remark+amount+'元'})
      const type=['工资','奖金','兼职'].includes(cat)?1:2
      assert(r.parsed && r.parsed.amount===amount && r.parsed.accountId===wallet[name] && r.parsed.billTime===billTime && r.parsed.type===type && r.parsed.categoryId===category(cat),JSON.stringify({text,r}))
      const {billId}=await api('ai/records/'+r.recordId+'/confirm',{confirmedData:{remark}})
      assert(billId)
      count++
      if(type===1)income+=amount
      else expense+=amount
    }
    const summary=await api('statistics/summary?month='+month)
    assert.equal(summary.income,income)
    assert.equal(summary.expense,+expense.toFixed(2))
    console.log(summary)
  }
  for(const [cat,amount] of [['',2450],['餐饮',450],['交通',160],['购物',300],['居住',1300],['娱乐',120]]){
    await api('budgets',{month:current,budgetType:cat?2:1,categoryId:cat?category(cat):null,amount})
  }
  assert.equal((await api('bills')).total,count+1)
  assert.equal((await api('ai/records?filter=posted')).total,count)
  assert.equal(count,96)
  assert.equal((await api('budgets?month='+current)).length,6)
  assert.equal((await api('accounts')).length,4)
  console.log('演示账本已核对：96 笔 AI 入账、1 笔转账、6 项预算、4 个账户。')

}

await main()
