<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { fetchTemplates, saveTemplate } from '@/api/annual'
import type { PosterTemplate } from '@/types/annual'

const templates = ref<PosterTemplate[]>([])
const loading = ref(true)
const editing = ref<PosterTemplate | null>(null)
const dialogOpen = ref(false)
const form = reactive({ name: '', styleKey: '', prompt: '', enabled: true, sort: 0 })

async function load(): Promise<void> {
  loading.value = true
  try {
    templates.value = await fetchTemplates(true)
  } finally {
    loading.value = false
  }
}

function openEdit(row: PosterTemplate): void {
  editing.value = row
  form.name = row.name
  form.styleKey = row.styleKey
  form.prompt = row.prompt
  form.enabled = row.enabled
  form.sort = row.sort
  dialogOpen.value = true
}

function openCreate(): void {
  editing.value = null
  form.name = ''
  form.styleKey = ''
  form.prompt = ''
  form.enabled = true
  form.sort = Math.max(0, ...templates.value.map((item) => item.sort + 1))
  dialogOpen.value = true
}

async function toggle(row: PosterTemplate): Promise<void> {
  await saveTemplate({
    id: row.id,
    name: row.name,
    styleKey: row.styleKey,
    prompt: row.prompt,
    enabled: !row.enabled,
    sort: row.sort
  })
  await load()
}

async function submit(): Promise<void> {
  if (!form.name.trim() || !form.styleKey.trim()) {
    ElMessage.warning('请填写名称与风格标识')
    return
  }
  if (!form.prompt.trim()) {
    ElMessage.warning('请填写风格提示词')
    return
  }
  const isEdit = Boolean(editing.value)
  await saveTemplate({
    id: editing.value?.id,
    name: form.name.trim(),
    styleKey: form.styleKey.trim(),
    prompt: form.prompt.trim(),
    enabled: form.enabled,
    sort: form.sort
  })
  dialogOpen.value = false
  await load()
  ElMessage.success(isEdit ? '模板已更新' : '模板已新增')
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="card-base px-24 py-16">
    <div class="mb-8 flex items-center justify-between">
      <div>
        <div class="font-16 font-semibold text-ink">风格模板</div>
        <div class="mt-2 font-12 text-muted">新增模板会自动生成缩略图与海报底图，保存后打卡机即时可选</div>
      </div>
      <el-button type="primary" @click="openCreate">
        <span class="i-tabler-plus mr-4 font-16" />新增模板
      </el-button>
    </div>
    <el-table :data="templates" size="large">
      <el-table-column label="模板" min-width="220">
        <template #default="{ row }">
          <div class="flex items-center gap-12">
            <img
              v-if="row.thumbUrl"
              :src="row.thumbUrl"
              class="h-56 w-42 rounded-4 object-cover"
              alt=""
            />
            <div>
              <div class="font-16 text-ink">{{ row.name }}</div>
              <div class="font-12 text-muted">{{ row.styleKey }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="prompt" label="风格提示词" min-width="380" show-overflow-tooltip />
      <el-table-column label="排序" width="90" align="right">
        <template #default="{ row }">
          <span class="tabular-nums">{{ row.sort }}</span>
        </template>
      </el-table-column>
      <el-table-column label="启用" width="90" align="center">
        <template #default="{ row }">
          <el-switch :model-value="row.enabled" @change="toggle(row)" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" align="right">
        <template #default="{ row }">
          <el-button text @click="openEdit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogOpen" :title="editing ? '编辑模板' : '新增模板'" width="620">
      <el-form :model="form" label-width="96">
        <el-form-item label="模板名称">
          <el-input v-model="form.name" maxlength="20" />
        </el-form-item>
        <el-form-item label="风格标识">
          <el-input v-model="form.styleKey" maxlength="20" placeholder="toon / pixel / cyber / ink" />
        </el-form-item>
        <el-form-item label="提示词">
          <el-input v-model="form.prompt" type="textarea" :rows="5" maxlength="600" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="99" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>



