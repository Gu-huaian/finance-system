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
        <el-button @click="draft = null">取消</el-button>
        <el-button type="primary" :loading="confirming" @click="handleConfirm">
          确认入账
        </el-button>
      </div>
    </el-card>

    <!-- AI 记录历史 -->
    <el-card shadow="never" v-loading="listLoading">
      <template #header>
        <span>AI 记账记录</span>
      </template>
      <el-table :data="records" empty-text="暂无解析记录">
        <el-table-column label="原始描述" prop="requestText" min-width="220" show-overflow-tooltip />
        <el-table-column label="解析结果" min-width="220">
          <template #default="{ row }">
            <span class="parse-result">{{ parseResultText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.status === 1" type="warning">待确认</el-tag>
            <el-tag v-else-if="row.status === 2" type="info">解析失败</el-tag>
            <el-tag v-else type="success">已入账</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="账单ID" width="90" align="center" prop="billId">
          <template #default="{ row }">{{ row.billId || '—' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="170" />
        <el-table-column label="操作" width="93" align="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" link type="primary" @click="resumeDraft(row)">继续编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pagination"
        layout="total, prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="current"
        @current-change="handlePageChange"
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
const pageSize = 10
const listLoading = ref(false)

const draftOptions = computed(() => {
  const type = draft.value ? draft.value.type : 2
  return categories.value.filter((c) => c.type === type)
})

function fillExample(ex) {
  inputText.value = ex
}

function parseResultText(row) {
  try {
    const p = JSON.parse(row.parseResult)
    if (!p) return '—'
    const amount = p.amount ? '¥' + formatMoney(p.amount) : '金额待补充'
    return [p.type === 1 ? '收入' : '支出', amount, p.accountName, p.categoryName, p.billTime].filter(Boolean).join(' · ')
  } catch {
    return row.parseResult || '—'
  }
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
    const parsed = JSON.parse(row.parseResult)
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
    if (res?.parsed) openDraft(res.parsed, res.recordId)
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
    loadRecords()
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    confirming.value = false
  }
}

async function loadRecords() {
  listLoading.value = true
  try {
    const res = await getAiRecords({ current: current.value, size: pageSize })
    records.value = res.records
    total.value = res.total
  } catch {
    // 请求层会显示网络或业务错误。
  } finally {
    listLoading.value = false
  }
}

function handlePageChange(page) {
  current.value = page
  loadRecords()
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
  justify-content: flex-end;
}
@media (max-width: 550px) { .ai-input { flex-wrap: wrap; } }
</style>
