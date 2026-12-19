# 一笔个人记账理财系统

Windows 本地演示版。前端使用 Vue 3 和 Vite，后端使用 Spring Boot，数据保存在本机 MySQL 中。首次运行可自动建库、安装前端依赖、启动服务并生成演示账本。

## 1. 首次启动

准备好 JDK 17、Maven 3.9.x、Node.js 24 LTS（含 npm）和 MySQL 8.0 服务端及命令行客户端。启动 MySQL，确保当前用户有创建演示库、建表和读写数据的权限。首次安装需要联网访问 npm 和 Maven 仓库。

在 PowerShell 中可以用以下命令检查环境。

```powershell
java -version
javac -version
mvn -v
node -v
npm.cmd -v
mysql --version
```

1. 在项目根目录找到 **start.cmd**。MySQL 使用本机 3306 端口、用户名 root 时，可以直接双击。其他配置请先按下节填写。
2. 按窗口提示输入本机 MySQL 密码。请勿输入网页的演示密码。若已在本地配置密码则不用再次输入。
3. 等待窗口出现 READY。浏览器会打开 [一笔首页](http://127.0.0.1:5174/)。使用期间保持启动窗口开启。只关闭网页后，可双击同一目录的 `start.cmd` 重新打开。结束使用时，输入 `q` 并回车或直接关闭启动窗口。若提示 Window cleanup unavailable，请用 `q` 退出。
4. 使用下表的演示账号登录。启动脚本默认只监听本机，不需要把数据库或应用端口开放给其他电脑。

| 用途 | 用户名 | 密码 |
| --- | --- | --- |
| 课堂演示 | show1 | show123456 |

此账号及数据仅用于本地展示。初始化脚本也会创建本地管理员 admin，初始密码为 123456。不要使用真实财务信息，也不要把默认配置直接部署到公网。

## 2. 本机配置

默认前端端口为 5174，后端为 8083。双击启动时可复制根目录的配置示例，编辑生成的文件。已配置的电脑不需要再次复制。

```powershell
if (!(Test-Path .env.local)) { Copy-Item .env.example .env.local }
```

| 变量 | 默认值或用途 |
| --- | --- |
| DB_NAME | finance_db。已有同名项目或需要全新演示时可改为 finance_class |
| DB_USERNAME、DB_PORT | root、3306。仅连接本机 |
| DB_PASSWORD | 默认启动时输入。如填写在本地文件中，包含 # 或空格的值请用引号包裹 |
| MYSQL_EXE | MySQL 客户端完整路径。脚本会先查找标准安装目录，再查 PATH |
| FRONTEND_PORT、SERVER_PORT | 5174、8083。修改后启动器会同步代理目标、演示脚本和浏览器地址 |
| SEED_DEMO | 1 自动生成样例，0 仅启动项目 |
| SHOW_USER、SHOW_PASSWORD | 可指定新的演示账号及登录密码 |
| OPEN_BROWSER | 1 自动打开，0 手工打开 |
| JWT_SECRET | 默认每次启动随机生成，重启后需重新登录。如需固定，使用仅本机保存的随机密钥，至少 32 字节 |

系统环境变量优先于根目录的 `.env.local`。此文件已被 Git 忽略。不要提交本机密码、令牌、数据库备份或真实账单。

## 3. 数据与演示顺序

脚本只对空库自动执行 `sql/init.sql`。已有六张项目表时跳过建表，表不全时停止。SQL 不含删表操作，重复执行不会覆盖同名用户或重复插入同名同类型的预设分类。它不负责迁移不同版本的旧表结构。若数据库有其他项目数据，请使用独立的 DB_NAME。

首次生成会创建现金、银行卡、支付宝和微信四个账户，按最近六个月每月 16 笔生成 **96 笔 AI 入账**，另有 1 笔账户转账和 6 项当月预算。数据通过项目接口解析、确认并核对月度汇总。月初运行会把当月样例安排在已有日期内。实际课堂新增的账单会保留。

- **财务总览** 查看近六个月趋势和本月结余。
- **AI 智能记账** 输入“今天微信收款100元”，核对收入方向，再确认入账。草稿与解析失败记录可单独筛选。
- **账单明细** 按微信筛选并核对新增记录，尝试导出 CSV。
- **预算管理与统计分析** 对照不同分类的预算进度和占比，说明转账不会重复计入月收入和月支出。

同名账号已存在时，启动脚本直接跳过演示数据生成，保留原密码和账单。样例脚本失败时会提示警告，网站仍可使用。如果上次生成中断、同名账号密码不同或需要新的月份样例，换一个新的 SHOW_USER 或 DB_NAME。若仅需使用自己的旧账号，设置 SEED_DEMO=0。

## 4. 手动启动和测试

以下为可选的 PowerShell 命令，使用默认库及端口。先启动 MySQL。手动启动时需要显式设置环境变量，根目录配置由一键启动器读取。请使用新库，若已有完整项目库则跳过初始化。

```powershell
mysql --default-character-set=utf8mb4 -u root -p -e "source sql/init.sql"
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'MySQL password' -AsSecureString)).Password
mvn -f backend/pom.xml spring-boot:run
```

在第二个终端进入项目根目录执行以下命令。

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

待 [健康检查](http://127.0.0.1:5174/api/health) 返回 ok 后，在第三个终端的项目根目录执行 `node tests/showcase.mjs`。单独运行脚本时可用环境变量 FRONTEND_PORT、SHOW_USER 和 SHOW_PASSWORD 覆盖默认值。

```powershell
# 以下检查按需执行。回归会另建普通测试账号，建议在专用测试库运行。
node tests/regression.mjs 5174
mvn -f backend/pom.xml test
npm.cmd --prefix frontend run build
```

## 5. 启动失败排查

- **端口占用**：同一目录启动完成后可重复双击打开网页。若刚关闭窗口，请等待几秒再试。其他版本仍在运行时请先退出旧版，或修改本地端口配置。不要在启动完成前连续双击。
- **Access denied**：检查 MySQL 用户名、密码和建库权限。有权限限制时，请先创建专用空库并授权。
- **找不到命令**：确认 JDK、Maven、Node.js 在 PATH 中。MySQL 客户端也可以单独设置 MYSQL_EXE。安装后重开终端。
- **下载失败**：检查 npm、Maven 网络和本机代理配置。首次下载可能需要数分钟。启动器优先用本机 Maven，找不到时尝试项目内的 Maven Wrapper。
- **登录后数据不同**：确认使用相同端口和演示账号。浏览器之间不共享登录状态，localhost 和 127.0.0.1 也分别保存登录状态。请以启动窗口打印的地址为准。
- **已有表但运行报错**：先用新库验证，保留原库。不执行旧版本文档中的重建或删表语句。


## 答辩演示

启动后双击 prepare-demo.cmd 创建独立答辩账号。详见 [答辩操作卡](答辩操作卡.md)。停用账户仍计入总资产，删除账户后从总资产移除，历史账单保留。
