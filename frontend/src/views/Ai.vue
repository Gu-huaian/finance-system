<template>
  <div class="ai-page">
    <PageHeading title="AI 智能助手" description="月度消费分析、一句话智能分类、月度总结，全部基于真实账单生成。" />

    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <!-- 月度分析 -->
        <el-tab-pane label="月度分析" name="analyze">
          <div class="tab-inner">
            <div class="toolbar">
              <el-date-picker
                v-model="analyzeMonthVal"
                type="month"
                value-format="YYYY-MM"
                placeholder="选择月份"
                aria-label="分析月份"
              />
              <el-button type="primary" :loading="analyzeLoading" :disabled="!analyzeMonthVal" @click="loadAnalyze">
                生成分析
              </el-button>
            </div>

            <div v-if="analyzeData" class="report">
              <div class="report-section">
                <h4>消费分析</h4>
                <p class="report-text">{{ analyzeData.analysis }}</p>
              </div>
              <div v-if="analyzeData.unreasonablePoints?.length" class="report-section">
                <h4>不合理消费点</h4>
                <ul class="report-list warn">
                  <li v-for="(point, index) in analyzeData.unreasonablePoints" :key="index">{{ point }}</li>
                </ul>
              </div>
              <div v-if="analyzeData.suggestions?.length" class="report-section">
                <h4>优化建议</h4>
                <ul class="report-list">
                  <li v-for="(suggest, index) in analyzeData.suggestions" :key="index">{{ suggest }}</li>
                </ul>
              </div>
            </div>
            <el-empty v-else-if="!analyzeLoading" description="选择月份后生成当月消费分析" />
          </div>
        </el-tab-pane>

        <!-- 智能分类 -->
        <el-tab-pane label="智能分类" name="classify">
          <div class="tab-inner">
            <div class="ai-input">
              <el-input
                v-model="classifyInput"
                placeholder="输入一句话，例如：昨天午饭花了25元"
                maxlength="100"
                clearable
                aria-label="收支描述"
                @keyup.enter="handleClassify"
              />
              <el-button type="primary" :loading="classifyLoading" @click="handleClassify">识别</el-button>
            </div>
            <div class="ai-examples">
              <span class="examples-label">试试这些例子</span>
              <button
                v-for="ex in examples"
                :key="ex"
                class="example-tag"
                type="button"
                @click="classifyInput = ex"
              >
                {{ ex }}
              </button>
            </div>

            <el-descriptions
              v-if="classifyResult"
              class="classify-result"
              :column="3"
              border
            >
              <el-descriptions-item label="分类">
                {{ classifyResult.categoryName }}
              </el-descriptions-item>
              <el-descriptions-item label="金额">
                <template #default>
                  <span>{{ classifyResult.amount > 0 ? '¥' + formatMoney(classifyResult.amount) : '未识别到金额' }}</span>
                </template>
              </el-descriptions-item>
              <el-descriptions-item label="置信度">
                {{ confidenceText(classifyResult.confidence) }}
              </el-descriptions-item>
            </el-descriptions>

            <template v-if="logs.length || logTotal > 0">
              <el-divider content-position="left">识别记录</el-divider>
              <el-table
                v-loading="logLoading"
                :data="logs"
                empty-text="暂无识别记录"
              >
                <el-table-column label="原始描述" prop="requestText" min-width="220" show-overflow-tooltip />
                <el-table-column label="识别分类" width="130">
                  <template #default="{ row }">{{ parseLog(row)?.categoryName || '—' }}</template>
                </el-table-column>
                <el-table-column label="识别金额" width="140">
                  <template #default="{ row }">
                    <span v-if="parseLog(row)?.amount > 0">¥{{ formatMoney(parseLog(row).amount) }}</span>
                    <span v-else>—</span>
                  </template>
                </el-table-column>
                <el-table-column label="置信度" width="110">
                  <template #default="{ row }">{{ confidenceText(parseLog(row)?.confidence) }}</template>
                </el-table-column>
                <el-table-column label="创建时间" prop="createdAt" width="170" />
              </el-table>
              <el-pagination
                v-if="logTotal > pageSize"
                class="pagination"
                layout="total, prev, pager, next"
                :total="logTotal"
                :page-size="pageSize"
                :current-page="logPage"
                @current-change="handleLogPage"
              />
            </template>
          </div>
        </el-tab-pane>

        <!-- 月度总结 -->
        <el-tab-pane label="月度总结" name="summary">
          <div class="tab-inner">
            <div class="toolbar">
              <el-date-picker
                v-model="summaryMonthVal"
                type="month"
                value-format="YYYY-MM"
                placeholder="选择月份"
                aria-label="总结月份"
              />
              <el-button type="primary" :loading="summaryLoading" :disabled="!summaryMonthVal" @click="loadSummary">
                生成总结
              </el-button>
            </div>
            <div v-if="summaryData" class="summary-text">{{ summaryData.summary }}</div>
            <el-empty v-else-if="!summaryLoading" description="选择月份后生成当月月度总结" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { analyzeMonth, classifyText, getClassifyLogs, summaryMonth } from '../api/ai'
import PageHeading from '../components/PageHeading.vue'
import { formatMoney, localMonth } from '../utils/finance'

const activeTab = ref('analyze')

// 月度分析
const analyzeMonthVal = ref(localMonth())
const analyzeLoading = ref(false)
const analyzeData = ref(null)

async function loadAnalyze() {
  if (!analyzeMonthVal.value || analyzeLoading.value) return
  analyzeLoading.value = true
  try {
    analyzeData.value = await analyzeMonth({ month: analyzeMonthVal.value })
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    analyzeLoading.value = false
  }
}

// 智能分类
const classifyInput = ref('')
const classifyLoading = ref(false)
const classifyResult = ref(null)
const examples = [
  '昨天午饭花了25元，用现金付的',
  '买衣服花了199.9元，支付宝付的',
  '地铁充值50元',
  '工资发了12000',
]

async function handleClassify() {
  const text = classifyInput.value.trim()
  if (!text) {
    ElMessage.warning('请先输入一句话')
    return
  }
  if (classifyLoading.value) return
  classifyLoading.value = true
  try {
    classifyResult.value = await classifyText({ text })
    loadLogs(1)
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    classifyLoading.value = false
  }
}

// 识别记录（分页）
const logs = ref([])
const logTotal = ref(0)
const logPage = ref(1)
const logLoading = ref(false)
const pageSize = 10

async function loadLogs(page = logPage.value) {
  logLoading.value = true
  try {
    const res = await getClassifyLogs({ pageNum: page, pageSize })
    logPage.value = page
    logs.value = res?.records ?? []
    logTotal.value = Number(res?.total ?? 0)
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    logLoading.value = false
  }
}

function handleLogPage(page) {
  loadLogs(page)
}

// 月度总结
const summaryMonthVal = ref(localMonth())
const summaryLoading = ref(false)
const summaryData = ref(null)

async function loadSummary() {
  if (!summaryMonthVal.value || summaryLoading.value) return
  summaryLoading.value = true
  try {
    summaryData.value = await summaryMonth({ month: summaryMonthVal.value })
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    summaryLoading.value = false
  }
}

// 工具函数
function parseLog(row) {
  if (!row) return null
  if (typeof row.parseResult === 'string') {
    try {
      return JSON.parse(row.parseResult)
    } catch {
      return null
    }
  }
  return row.parseResult
}

function confidenceText(value) {
  return value != null ? Math.round(Number(value) * 100) + '%' : '—'
}

onMounted(() => {
  loadLogs(1)
})
</script>

<style scoped>
.ai-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.tab-inner {
  padding: 4px 2px 2px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
}

.ai-input {
  display: flex;
  gap: 12px;
}

.ai-examples {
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

.report {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.report-section h4 {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
}

.report-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.8;
  color: var(--text);
  white-space: pre-line;
}

.report-list {
  margin: 0;
  padding-left: 18px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--text);
}

.report-list.warn { color: var(--danger, #e88080); }

.classify-result {
  margin-top: 4px;
}

.summary-text {
  font-size: 15px;
  line-height: 2;
  color: var(--text);
  white-space: pre-line;
  border-left: 3px solid var(--primary);
  padding: 4px 0 4px 14px;
  background: var(--accent-soft);
  border-radius: 0 8px 8px 0;
  padding-right: 14px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 550px) {
  .ai-input { flex-wrap: wrap; }
  .toolbar { flex-wrap: wrap; }
}
</style>