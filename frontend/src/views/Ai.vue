<template>
  <div class="ai-page">
    <PageHeading title="AI 智能记账" description="用一句话描述收支，核对识别出的草稿后确认入账。" />
    <!-- AI 记账输入区 -->
    <el-card shadow="never" class="ai-composer">
      <div class="ai-title">
        <span class="ai-title-icon"><el-icon><MagicStick /></el-icon></span>
        <div>
          <h2 class="ai-title-main">描述一笔收支</h2>
          <div class="ai-title-sub">
            写上金额与用途，也可注明付款账户和日期。
          </div>
        </div>
      </div>
      <div class="ai-input">
        <el-input
          ref="description"
          v-model="inputText"
          size="large"
          placeholder="试试输入：昨天午饭花了25元，用现金付的"
          aria-label="收支描述"
          maxlength="300"
          clearable
          @keyup.enter="handleParse"
        />
        <el-button
          type="primary"
          size="large"
          :loading="parsing"
          :icon="MagicStick"
          @click="handleParse"
        >
          智能解析
        </el-button>
      </div>
      <div class="ai-examples">
        <span class="examples-label">试试这些例子</span>
        <button
          v-for="ex in examples"
          :key="ex"
          class="example-tag"
          type="button"
          @click="fillExample(ex)"
        >
          {{ ex }}
        </button>
      </div>
    </el-card>

    <!-- 解析结果草稿卡片 -->
    <el-card
      v-if="draft"
      shadow="never"
      class="draft-card"
    >
      <template #header>
        <div class="draft-header">
          <span>解析结果</span>
          <el-tag size="small" type="primary">需要确认后入账</el-tag>
        </div>
      </template>
      <el-form label-position="top" class="draft-form">
        <el-row :gutter="16">
          <el-col :xs="12" :md="8">
            <el-form-item label="类型">
              <el-select v-model="draft.type" style="width: 100%" @change="draft.categoryId = null">
                <el-option :label="'支出'" :value="2" />
                <el-option :label="'收入'" :value="1" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="12" :md="8">
            <el-form-item label="金额">
              <el-input-number
                v-model="draft.amount"
                :precision="2"
                :min="0.01"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="12" :md="8">
            <el-form-item label="日期">
              <el-date-picker
                v-model="draft.billTime"
                type="date"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="12" :md="8">
            <el-form-item label="账户">
              <el-select
                v-model="draft.accountId"
                style="width: 100%"
              >
                <el-option
                  v-for="a in accounts"
                  :key="a.id"
                  :label="a.name"
                  :value="a.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="12" :md="8">
            <el-form-item label="分类">
              <el-select
                v-model="draft.categoryId"
                style="width: 100%"
              >
                <el-option
                  v-for="c in draftOptions"
                  :key="c.id"
                  :label="c.name"
                  :value="c.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="备注">
              <el-input v-model="draft.remark" placeholder="可选" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div class="draft-actions">
        <el-button @click="draft = null">保留草稿并关闭</el-button>
        <el-button type="primary" :loading="confirming" @click="handleConfirm">
          确认入账
        </el-button>
      </div>
    </el-card>

    <!-- AI 记录历史 -->
    <el-card shadow="never" v-loading="listLoading">
      <template #header>
        <div class="history-head">
          <strong>AI 记账记录</strong>
          <el-radio-group v-model="filter" size="small" aria-label="记录筛选" @change="handlePageChange(1)">
            <el-radio-button value="posted">已入账</el-radio-button>
            <el-radio-button value="draft">草稿</el-radio-button>
            <el-radio-button value="failed">解析失败</el-radio-button>
            <el-radio-button value="all">全部</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <el-table :data="records" :empty-text="emptyLabel[filter]">
        <el-table-column label="原始描述" prop="requestText" min-width="220" show-overflow-tooltip />
        <el-table-column  :label="filter === 'posted' ? '确认结果' : '记录详情'" min-width="220">
          <template #default="{ row }">
            <span class="parse-result">{{ parseResultText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.billId || row.isLegacy" type="success">已入账</el-tag>
            <el-tag v-else-if="row.status === 1" type="warning">未入账草稿</el-tag>
            <el-tag v-else-if="row.status === 2" type="info">解析失败</el-tag>
            <el-tag v-else type="info">未关联账单</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="账单ID" width="90" align="center" prop="billId">
          <template #default="{ row }">{{ row.billId || '—' }}</template>
        </el-table-column>
        <el-table-column v-if="filter !== 'posted'" label="创建时间"  prop="createTime" width="170" />
        <el-table-column v-if="filter !== 'posted'" label="操作"  width="93" align="right">
          <template #default="{ row }">
            <el-button v-if="!row.billId && !row.isLegacy && row.status === 1" link type="primary" @click="resumeDraft(row)">继续编辑</el-button>
            <el-button v-else-if="row.status === 2" link type="primary" @click="retry(row)">修改描述</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pagination"
        layout="total, sizes, prev, pager, next, jumper"
        :page-sizes="[5, 10, 20, 50]"
        :pager-count="5"
        :total="total"
        :page-size="pageSize"
        :current-page="current"
        @update:current-page="handlePageChange"
        @update:page-size="handleSizeChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { MagicStick } from '@element-plus/icons-vue'
import { parseText, getAiRecords, confirmAiRecord } from '../api/ai'
import { getAccounts, getAccountDetail } from '../api/accounts'
import { getCategories } from '../api/categories'
import PageHeading from '../components/PageHeading.vue'
import { formatMoney } from '../utils/finance'

const description = ref(null)
const filter = ref('posted')
const emptyLabel = { posted: '确认入账后，账单会出现在这里', draft: '暂无待确认的草稿', failed: '没有解析失败的记录', all: '暂无记账记录' }
const inputText = ref('')
const examples = [
  '昨天午饭花了25元，用现金付的',
  '买衣服花了199.9元，支付宝付的',
  '地铁充值50元',
  '工资发了12000',
]

const parsing = ref(false)
const confirming = ref(false)
const draft = ref(null)

const accounts = ref([])
const categories = ref([])
const records = ref([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(5)
const listLoading = ref(false)

const draftOptions = computed(() => {
  const type = draft.value ? draft.value.type : 2
  return categories.value.filter((c) => c.type === type)
})

function retry(row) {
  draft.value = null
  inputText.value = row.requestText
  description.value?.focus()
  description.value?.$el.scrollIntoView({ block: 'center' })
}

function fillExample(ex) {
  inputText.value = ex
}

function classifyRecord(row) {
  let parsed = null
  try {
    parsed = JSON.parse(row.parseResult)
  } catch {
    // Retain the source text for older records without a readable draft.
  }
  const isLegacy = !row.billId && row.status === 1 && parsed?.confidence != null && parsed.type == null
  return { ...row, parsed, isLegacy }
}

function parseResultText(row) {
  const p = row.parsed
  if (row.status === 2) return p?.hint || '请修改描述后重试'
  if (!p) return '—'
  const amount = p.amount ? '¥' + formatMoney(p.amount) : '金额待补充'
  const direction = row.isLegacy ? '' : p.type === 1 ? '收入' : '支出'
  return [direction, amount, p.accountName, p.categoryName, p.billTime].filter(Boolean).join(' · ')
}

function openDraft(parsed, recordId) {
  draft.value = {
    type: parsed.type,
    amount: parsed.amount == null ? undefined : Number(parsed.amount),
    billTime: parsed.billTime?.slice(0, 10),
    accountId: parsed.accountId,
    categoryId: parsed.categoryId,
    remark: parsed.remark || '',
    recordId,
  }
}

async function resumeDraft(row) {
  try {
    const parsed = row.parsed
    if (!parsed) return
    inputText.value = row.requestText
    openDraft(parsed, row.id)
    await nextTick()
    document.querySelector('.draft-card')?.scrollIntoView({ block: 'nearest' })
  } catch {
    ElMessage.warning('此记录没有可编辑的草稿')
  }
}

async function handleParse() {
  if (parsing.value || confirming.value) return
  const text = inputText.value.trim()
  if (!text) {
    ElMessage.warning('请输入要记账的描述')
    return
  }
  parsing.value = true
  draft.value = null
  try {
    const res = await parseText({ text })
    filter.value = res?.parsed ? 'draft' : 'failed'
    if (res?.parsed) openDraft(res.parsed, res.recordId)
    else ElMessage.warning(res?.hint || '请提供一笔明确的金额和收支描述')
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    parsing.value = false
    current.value = 1
    loadRecords()
  }
}

async function handleConfirm() {
  if (!draft.value || confirming.value) return
  const { type, amount, billTime, accountId, categoryId, remark, recordId } = draft.value
  if (!(amount > 0) || !billTime || !accounts.value.some((a) => a.id === accountId) || !draftOptions.value.some((c) => c.id === categoryId)) {
    ElMessage.warning('请补全金额、日期、可用账户和分类')
    return
  }
  confirming.value = true
  try {
    const confirmedData = { type, amount, billTime, accountId, categoryId, remark: remark || null }
    await confirmAiRecord(recordId, { confirmedData })
    ElMessage.success('账单已入账')
    draft.value = null
    inputText.value = ''
    filter.value = 'posted'
    handlePageChange(1)
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    confirming.value = false
  }
}

let requestId = 0
async function loadRecords() {
  const id = ++requestId
  listLoading.value = true
  try {
    const res = await getAiRecords({ current: current.value, size: pageSize.value, filter: filter.value })
    if (id !== requestId) return
    records.value = res.records.map(classifyRecord)
    total.value = res.total
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    if (id === requestId) listLoading.value = false
  }
}

function handlePageChange(page) {
  current.value = page
  loadRecords()
}

function handleSizeChange(size) {
  pageSize.value = size
  handlePageChange(1)
}

async function loadBaseData() {
  const [accountList, categoryList] = await Promise.all([
    getAccounts(),
    getCategories(),
  ])
  const details = await Promise.all(accountList.map((a) => a.status === undefined ? getAccountDetail(a.id).catch(() => a) : a))
  accounts.value = details.filter((a) => a.status !== 0)
  categories.value = categoryList
}

onMounted(() => {
  loadBaseData().catch(() => {})
  loadRecords()
})
</script>

<style scoped>
.history-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.ai-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.ai-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.ai-title-icon {
  display: grid;
  place-items: center;
  width: 45px;
  height: 45px;
  border-radius: 12px;
  background: var(--accent-soft);
  color: var(--primary);
  font-size: 23px;
}

.ai-title-main {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
}

.ai-title-sub {
  font-size: 13px;
  color: var(--muted);
  margin-top: 2px;
}

.ai-input {
  display: flex;
  gap: 12px;
}

.ai-examples {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.examples-label {
  font-size: 13px;
  color: var(--muted);
}

.example-tag {
  cursor: pointer;
  color: var(--primary);
  background: var(--accent-soft);
  border: 1px solid var(--line);
  border-radius: 7px;
  padding: 5px 8px;
}

.example-tag:hover { background: var(--accent-hover); }
.ai-composer { background: linear-gradient(155deg, var(--accent-soft), var(--surface) 75%); }
.draft-card {
  border-color: var(--control-line);
}

.draft-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.draft-form {
  margin-top: 8px;
}

.draft-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 4px;
}

.parse-result {
  font-size: 13px;
  color: var(--text);
}

.pagination {
  margin-top: 16px;
  display: flex;
  flex-wrap: wrap;
  row-gap: 8px;
  justify-content: flex-end;
}
@media (max-width: 550px) { .ai-input { flex-wrap: wrap; } }
</style>
