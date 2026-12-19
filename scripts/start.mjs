import { spawn, spawnSync } from 'node:child_process'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { createHash, randomBytes } from 'node:crypto'
import { createServer } from 'node:net'
import { fileURLToPath } from 'node:url'
import { join } from 'node:path'
import { setTimeout as delay } from 'node:timers/promises'

process.chdir(fileURLToPath(new URL('../', import.meta.url)))
if (existsSync('.env.local')) process.loadEnvFile('.env.local')
const env = process.env
const children = []
const shutdown = new AbortController()
const instanceFile = 'frontend/node_modules/.finance-running.json'
const cmd = env.ComSpec || 'cmd.exe'
const origin = 'http://127.0.0.1:'
const publicEnv = { ...env }
for (const key of ['MYSQL_PWD','DB_PASSWORD','DB_URL','JWT_SECRET','SHOW_PASSWORD']) delete publicEnv[key]

function run(command, args, options = {}) {
  const result = spawnSync(command, args, { encoding:'utf8', stdio:'inherit', env:publicEnv, ...options })
  if (result.error) throw result.error
  if (result.status !== 0) throw Error(command + ' 执行失败，请查看上方错误信息。')
  return result.stdout?.trim()
}
function port(value) {
  const n = Number(value)
  if (!Number.isInteger(n) || n < 1 || n > 65535) throw Error('无效端口 '+value)
  return n
}
function checkPort(n) {
  return new Promise((resolve,reject)=>{
    const socket = createServer()
    socket.once('error',()=>reject(Error('端口 '+n+' 已被占用，请先关闭旧服务或修改 .env.local。')))
    socket.listen(n,'127.0.0.1',()=>socket.close(resolve))
  })
}
function start(exe,args,cwd,vars) {
  const child=spawn(exe,args,{cwd,env:{...publicEnv,...vars},stdio:['ignore','inherit','inherit']})
  children.push(child)
  child.on('error', err=>{console.error(err.message); stop(1)})
  child.on('exit',code=>{if(shutdown.signal.aborted) return; console.error(cwd+' 服务已退出，退出码 '+code);stop(1)})
}
function stop(code=0) {
  if (shutdown.signal.aborted) return
  shutdown.abort()
  process.exitCode = code
  process.stdin.destroy()
  process.removeAllListeners('SIGINT')
  process.removeAllListeners('SIGTERM')
  process.removeAllListeners('SIGHUP')
  for(const child of children.reverse()) {
    if(child.pid && child.exitCode===null) {
      spawnSync('taskkill.exe',['/pid',String(child.pid),'/t','/f'],{stdio:'ignore'})
    }
  }
}
process.on('SIGINT',()=>stop())
process.on('SIGTERM',()=>stop())
process.on('SIGHUP',()=>stop())
function openPage(url) {
  if (env.OPEN_BROWSER === '0') return
  // 重复启动时也要等 Explorer 接收打开请求后再退出。
  const browser = spawn('explorer.exe',[url],{stdio:'ignore',env:publicEnv})
  browser.on('error',()=>console.warn('请手动打开 '+url))
}
async function healthy(url) {
  try {
    const res = await fetch(url+'/api/health',{
      signal:AbortSignal.any([shutdown.signal,AbortSignal.timeout(2000)]),
      redirect:'error'
    })
    return res.ok && (await res.text()).trim()==='ok'
  } catch { return false }
}
async function running(front,back) {
  try {
    const info = JSON.parse(readFileSync(instanceFile,'utf8'))
    if (info.front !== front || info.back !== back || !Number.isSafeInteger(info.pid) || info.pid <= 0) return false
    process.kill(info.pid,0) // 只检查原启动器是否仍在运行
    return await healthy(origin+front) && await healthy(origin+back)
  } catch { return false }
}
async function ready(url,timeout) {
  const deadline=Date.now()+timeout
  do {
    if (await healthy(url)) return
    await delay(600,undefined,{signal:shutdown.signal})
  } while(Date.now()<deadline)
  throw Error(url+' 启动超时，请检查上方构建日志和网络。')
}

async function main() {
  const front=port(env.FRONTEND_PORT || 5174)
  const back=port(env.SERVER_PORT || 8083)
  const dbPort=port(env.DB_PORT || 3306)
  if(new Set([front,back,dbPort]).size!==3) throw Error('三个端口不能相同')
  const url=origin+front
  if (await running(front,back)) {
    console.log('服务已在运行，重新打开 '+url+'，请保留原启动窗口。')
    openPage(url)
    return
  }
  // 关闭终端后给 Windows 留出释放监听端口的时间。
  for(let attempt=0; ; attempt++) {
    try {
      await Promise.all([checkPort(front),checkPort(back)])
      break
    } catch (err) {
      if(attempt>=5) throw err
      await delay(500,undefined,{signal:shutdown.signal})
    }
  }
  const db=env.DB_NAME || 'finance_db'
  if(!/^[a-zA-Z][a-zA-Z0-9_]{0,63}$/.test(db)) throw Error('请使用英文字母开头的数据库名，仅允许字母、数字、下划线。')
  const user=env.DB_USERNAME || 'root'
  let password=env.DB_PASSWORD
  if(password===undefined) {
    console.log('请输入 MySQL 用户 '+user+' 的密码（输入时不回显），按回车继续。')
    const prompt = "$p=Read-Host 'MySQL password' -AsSecureString; [Console]::OutputEncoding=[Text.UTF8Encoding]::new($false); [Console]::Write('PWD64:'+ [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes(([System.Net.NetworkCredential]::new('', $p)).Password)))"
    const result=spawnSync('powershell.exe',['-NoProfile','-Command',prompt],{encoding:'utf8',stdio:['inherit','pipe','inherit']})
    if(result.status!==0) throw Error('无法读取密码，请在 .env.local 配置 DB_PASSWORD')
    const encoded=result.stdout.match(/PWD64:([A-Za-z0-9+/=]*)/)
    if(!encoded) throw Error('未收到密码，请在 .env.local 配置 DB_PASSWORD')
    password=Buffer.from(encoded[1],'base64').toString('utf8')
  }
  const defaultMysql=join(env.ProgramFiles || 'C:/Program Files','MySQL','MySQL Server 8.0','bin','mysql.exe')
  const mysql=env.MYSQL_EXE || (existsSync(defaultMysql)?defaultMysql:'mysql.exe')
  const query=sql=>run(mysql,['--no-defaults','--protocol=tcp','-h','127.0.0.1','-P',String(dbPort),'-u',user,'--default-character-set=utf8mb4','-BN'],{
    env:{...publicEnv,MYSQL_PWD:password},stdio:['pipe','pipe','inherit'],input:sql
  })
  run('java.exe',['-version'])
  const maven=spawnSync('where.exe',['mvn.cmd'],{stdio:'ignore'}).status===0?'mvn.cmd':'mvnw.cmd'
  const tables=query("SELECT table_name FROM information_schema.tables WHERE table_schema='"+db+"';")
  console.log('本地数据库 '+db+'，MySQL 端口 '+dbPort)
  if(!tables) {
    const sql=readFileSync('sql/init.sql','utf8').replaceAll('finance_db',db)
    query(sql)
    console.log('空库初始化完成。')
  } else {
    const found=new Set(tables.split(/\s+/))
    for(const name of ['sys_user','category','account','bill','budget','ai_record']) {
      if(!found.has(name)) throw Error('已有数据库缺表 '+name+'，已停止。请为演示选择新的 DB_NAME。')
    }
    console.log('检测到已有项目表，跳过初始化。')
  }
  const hash=createHash('sha256').update(readFileSync('frontend/package-lock.json')).update(readFileSync('frontend/package.json')).digest('hex')
  const stamp='frontend/node_modules/.finance-lock'
  if(!existsSync(stamp) || !existsSync('frontend/node_modules/vite/bin/vite.js') || readFileSync(stamp,'utf8')!==hash) {
    run(cmd,['/d','/c','npm.cmd ci --no-audit --no-fund'],{cwd:'frontend'})
    writeFileSync(stamp,hash)
  }
  start(cmd,['/d','/c',maven+' spring-boot:run'],'backend',{
    SERVER_PORT:String(back),SERVER_ADDRESS:'127.0.0.1',DB_USERNAME:user,DB_PASSWORD:password,
    DB_URL:'jdbc:mysql://127.0.0.1:'+dbPort+'/'+db+'?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai',
    JWT_SECRET:env.JWT_SECRET || randomBytes(32).toString('hex')
  })
  await ready(origin+back,600000)
  start(process.execPath,['node_modules/vite/bin/vite.js'],'frontend',{
    FRONTEND_PORT:String(front),VITE_API_MODE:'live',VITE_API_BASE_URL:'/api',VITE_API_PROXY_TARGET:origin+back
  })
  await ready(url,60000)
  const username=env.SHOW_USER || 'show1'
  let demo='未自动创建'
  if(env.SEED_DEMO!=='0') {
    try {
      // 用十六进制传入用户名，避免引号或特殊字符改变查询。
      const hex=Buffer.from(username,'utf8').toString('hex')
      const exists=query("SELECT EXISTS(SELECT 1 FROM `"+db+"`.sys_user WHERE username=CONVERT(0x"+hex+" USING utf8mb4));")
      if(exists==='1') {
        console.log('演示账号已存在，保留原密码和全部数据，跳过样例生成。')
      } else {
        const seed=spawnSync(process.execPath,['tests/showcase.mjs'],{stdio:'inherit',env:{
          ...publicEnv, FRONTEND_PORT:String(front),SHOW_PASSWORD:env.SHOW_PASSWORD || 'show123456'
        }})
        if(seed.error) throw seed.error
        if(seed.status!==0) throw Error('演示脚本异常退出 '+(seed.signal || seed.status))
      }
      demo=username
    } catch (error) {
      demo='未完成样例准备'
      console.warn(error.message+'。网站仍可用，请核对样例或使用独立账号。')
    }
  }
  await ready(url,10000)
  writeFileSync(instanceFile,JSON.stringify({pid:process.pid,front,back}))
  console.log('READY '+url+'  演示用户：'+demo)
  openPage(url)
  console.log('使用时请保持本窗口打开。只关网页后可再次双击 start.cmd。输入 q 回车或关闭本窗口可停止服务。')
  process.stdin.on('data',chunk=>{if(chunk.toString().trim()==='q') stop()})
}
main().catch(error=>{if(!shutdown.signal.aborted) {console.error(error.message); stop(1)}})

