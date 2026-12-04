<template>
  <div class="categories-page">
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <el-radio-group v-model="filterStore.type" @change="loadCategories">
          <el-radio-button :label="''">全部</el-radio-button>
          <el-radio-button :label="1">收入分类</el-radio-button>
          <el-radio-button :label="2">支出分类</el-radio-button>
        </el-radio-group>
        <el-button type="primary" :icon="Plus" @click="openDialog()">
          新增分类
        </el-button>
      </div>
    </el-card>

    <el-card shadow="never" v-loading="loading">
      <el-table :data="tableData" border stripe>
        <el-table-column label="ID" prop="id" width="70" align="center" />
        <el-table-column label="图标" width="80" align="center">
          <template #default="{ row }">
            <el-icon :size="22" :color="iconColor(row.type)">
              <component :is="iconMap[row.icon] || Menu" />
            </el-icon>
          </template>
        </el-table-column>
        <el-table-column label="名称" prop="name" min-width="140" />
        <el-table-column label="类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="row.type === 1 ? 'success' : 'warning'">
              {{ row.type === 1 ? '收入' : '支出' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="排序值" prop="sortOrder" width="100" align="center" />
        <el-table-column label="数据来源" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.userId === 0 ? 'info' : 'primary'">
              {{ row.userId === 0 ? '系统' : '自定义' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑分类' : '新增分类'"
      width="480px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
      >
        <el-form-item label="分类名称" prop="name">
          <el-input
            v-model="form.name"
            placeholder="请输入分类名称（1-20 字符）"
            maxlength="20"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type" :disabled="!!form.id">
            <el-radio :label="1">收入</el-radio>
            <el-radio :label="2">支出</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="图标" prop="icon">
          <el-select v-model="form.icon" placeholder="请选择图标" clearable>
            <el-option
              v-for="(icon, key) in iconMap"
              :key="key"
              :label="iconLabel(key)"
              :value="key"
            >
              <el-icon style="vertical-align: middle">
                <component :is="icon" />
              </el-icon>
              <span style="margin-left: 8px">{{ iconLabel(key) }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="排序值" prop="sortOrder">
          <el-input-number
            v-model="form.sortOrder"
            :min="0"
            :max="9999"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          确 定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Menu,
  Food,
  Van,
  ShoppingBag,
  Goods,
  Money,
  Briefcase,
  TrendCharts,
  CreditCard,
} from '@element-plus/icons-vue'
import {
  getCategories,
  addCategory,
  updateCategory,
  deleteCategory,
} from '../api/categories'

const iconMap = {
  food: Food,
  van: Van,
  shopping: ShoppingBag,
  game: Goods,
  money: Money,
  briefcase: Briefcase,
  trend: TrendCharts,
  pet: CreditCard,
}

function iconLabel(key) {
  const labels = {
    food: '餐饮',
    van: '交通',
    shopping: '购物',
    game: '娱乐',
    money: '工资',
    briefcase: '兼职',
    trend: '理财',
    pet: '宠物',
  }
  return labels[key] || key
}

function iconColor(type) {
  return type === 1 ? '#67C23A' : '#E6A23C'
}

const loading = ref(false)
const tableData = ref([])
const filterStore = reactive({ type: '' })

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({ id: null, name: '', type: 2, icon: '', sortOrder: 0 })

const rules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { min: 1, max: 20, message: '长度 1-20 个字符', trigger: 'blur' },
  ],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
}

async function loadCategories() {
  loading.value = true
  try {
    const res = await getCategories(
      filterStore.type ? { type: filterStore.type } : {}
    )
    tableData.value = res
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      name: row.name,
      type: row.type,
      icon: row.icon,
      sortOrder: row.sortOrder,
    })
  } else {
    Object.assign(form, {
      id: null,
      name: '',
      type: filterStore.type === 1 ? 1 : 2,
      icon: '',
      sortOrder: 0,
    })
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (form.id) {
      await updateCategory(form.id, {
        name: form.name,
        icon: form.icon,
        sortOrder: form.sortOrder,
      })
      ElMessage.success('修改成功')
    } else {
      await addCategory({
        name: form.name,
        type: form.type,
        icon: form.icon,
        sortOrder: form.sortOrder,
      })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadCategories()
  } catch (e) {
    // 错误提示已由拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(
    `确定删除分类「${row.name}」吗？`,
    '删除确认',
    {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      try {
        await deleteCategory(row.id)
        ElMessage.success('删除成功')
        loadCategories()
      } catch (e) {
        // 文档规定：存在关联账单时禁止删除，拦截器已弹出后端/模拟提示
      }
    })
    .catch(() => {})
}

onMounted(loadCategories)
</script>

<style scoped>
.categories-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar-card :deep(.el-card__body) {
  padding: 12px 16px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>