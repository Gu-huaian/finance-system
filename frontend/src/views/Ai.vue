<template>
  <div class="ai-page">
    <!-- AI 记账输入区 -->
    <el-card shadow="never">
      <div class="ai-title">
        <span class="ai-title-icon">🤖</span>
        <div>
          <div class="ai-title-main">AI 智能记账</div>
          <div class="ai-title-sub">
            用一句话记账，AI 帮你识别账户、分类和金额，确认后入账
          </div>
        </div>
      </div>
      <div class="ai-input">
        <el-input
          v-model="inputText"
          size="large"
          placeholder="试试输入：昨天午饭花了25元，用现金付的"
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
        <span class="examples-label">试试：</span>
        <el-tag
          v-for="(ex, i) in examples"
          :key="i"
          class="example-tag"
          effect="plain"
          @click="fillExample(ex)"
        >
          {{ ex }}
        </el-tag>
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
      <el-form label-width="80px" class="draft-form">
        <el-row :gutter="16">
          <el-col :xs="12" :md="8">
            <el-form-item label="类型">
              <el-select v-model="draft.type" style="width: 100%">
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
                @change="refreshDraftNames"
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
                @change="refreshDraftNames"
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
      <el-table :data="records" border stripe>
        <el-table-column label="ID" prop="id" width="70" align="center" />
        <el-table-column label="原始描述" prop="requestText" min-width="220" show-overflow-tooltip />
        <el-table-column label="解析结果" min-width="220">
          <template #default="{ row }">
            <span class="parse-result">{{ parseResultText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.status === 2" type="warning">待确认</el-tag>
            <el-tag v-else-if="row.status === 1" type="info">解析失败</el-tag>
            <el-tag v-else type="success">已入账</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="账单ID" width="90" align="center" prop="billId">
          <template #default="{ row }">{{ row.billId || '—' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="170" />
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
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { MagicStick } from '@element-plus/icons-vue'
import { parseText, getAiRecords, confirmAiRecord } from '../api/ai'
import { getAccounts } from '../api/accounts'
import { getCategories } from '../api/categories'

const inputText = ref('')
const examples = [
  '昨天午饭花了25元，用现金付的',
  '双十二买衣服花了199.9，支付宝付的',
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
    return `${p.type === 1 ? '收' : '支'} ¥${Number(p.amount).toFixed(2)} · ${p.accountName || ''} · ${p.categoryName || ''} · ${p.billTime}`
  } catch {
    return row.parseResult
  }
}

function refreshDraftNames() {
  if (!draft.value) return
  const account = accounts.value.find((a) => a.id === draft.value.accountId)
  const category = categories.value.find((c) => c.id === draft.value.categoryId)
  draft.value.accountName = account ? account.name : ''
  draft.value.categoryName = category ? category.name : ''
}

async function handleParse() {
  const text = inputText.value.trim()
  if (!text) {
    ElMessage.warning('请输入要记账的描述')
    return
  }
  parsing.value = true
  try {
    const res = await parseText({ text })
    draft.value = {
      type: res.parsed.type,
      amount: res.parsed.amount,
      billTime: res.parsed.billTime,
      accountId: res.parsed.accountId,
      accountName: res.parsed.accountName,
      categoryId: res.parsed.categoryId,
      categoryName: res.parsed.categoryName,
      remark: '',
      recordId: res.recordId,
    }
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    parsing.value = false
  }
}

async function handleConfirm() {
  if (!draft.value) return
  confirming.value = true
  try {
    const confirmedData = {
      amount: draft.value.amount,
      billTime: draft.value.billTime,
      remark: draft.value.remark || null,
    }
    if (draft.value.accountId) confirmedData.accountId = draft.value.accountId
    if (draft.value.categoryId) confirmedData.categoryId = draft.value.categoryId
    const res = await confirmAiRecord(draft.value.recordId, { confirmedData })
    ElMessage.success(`已入账，生成账单 #${res.billId}`)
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
  accounts.value = accountList
  categories.value = categoryList
}

onMounted(() => {
  loadBaseData()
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
  font-size: 32px;
  line-height: 1;
}

.ai-title-main {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}

.ai-title-sub {
  font-size: 13px;
  color: #909399;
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
  color: #909399;
}

.example-tag {
  cursor: pointer;
}

.draft-card {
  border: 1px solid #409eff66;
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
  color: #606266;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>