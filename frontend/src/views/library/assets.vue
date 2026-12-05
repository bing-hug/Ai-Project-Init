<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadFile } from 'element-plus'
import {
  deleteAsset,
  fetchAssets,
  saveAsset
} from '@/api/annual'
import type { KioskAsset, KioskAssetKind } from '@/types/annual'
import AdminShell from './components/AdminShell.vue'

const tab = ref<KioskAssetKind>('OUTFIT')
const list = ref<KioskAsset[]>([])
const loading = ref(false)
const dialogOpen = ref(false)
const saving = ref(false)
const editing = ref<KioskAsset | null>(null)
const selectedFile = ref<File | null>(null)
const selectedFileName = ref('')
const form = reactive({
  name: '',
  prompt: '',
  enabled: true,
  sort: 0
})

const kindLabel = computed(() => (tab.value === 'OUTFIT' ? '服装' : '背景'))

async function load(): Promise<void> {
  loading.value = true
  try {
    list.value = await fetchAssets(tab.value, true)
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editing.value = null
  selectedFile.value = null
  selectedFileName.value = ''
  form.name = ''
  form.prompt = ''
  form.enabled = true
  form.sort = Math.max(0, ...list.value.map((item) => item.sort + 10))
  dialogOpen.value = true
}

function openEdit(row: KioskAsset): void {
  editing.value = row
  selectedFile.value = null
  selectedFileName.value = ''
  form.name = row.name
  form.prompt = row.prompt
  form.enabled = row.enabled
  form.sort = row.sort
  dialogOpen.value = true
}

function onFileChange(file: UploadFile): void {
  selectedFile.value = file.raw || null
  selectedFileName.value = file.name || ''
}

async function toggle(row: KioskAsset): Promise<void> {
  await saveAsset({
    id: row.id,
    kind: row.kind,
    name: row.name,
    prompt: row.prompt,
    enabled: !row.enabled,
    sort: row.sort
  })
  await load()
}

async function remove(row: KioskAsset): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `删除后打卡机不再显示这套${kindLabel.value}，已生成的海报不受影响`,
      `删除${kindLabel.value}`,
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    return
  }
  await deleteAsset(row.id)
  ElMessage.success('已删除')
  await load()
}

async function submit(): Promise<void> {
  if (!form.name.trim()) {
    ElMessage.warning(`请填写${kindLabel.value}名称`)
    return
  }
  if (!editing.value && !selectedFile.value) {
    ElMessage.warning('请上传素材图片')
    return
  }
  saving.value = true
  try {
    await saveAsset(
      {
        id: editing.value?.id,
        kind: tab.value,
        name: form.name.trim(),
        prompt: form.prompt.trim(),
        enabled: form.enabled,
        sort: form.sort
      },
      selectedFile.value || undefined
    )
    dialogOpen.value = false
    await load()
    ElMessage.success(editing.value ? '素材已更新' : '素材已新增')
  } finally {
    saving.value = false
  }
}

watch(tab, () => {
  dialogOpen.value = false
  void load()
})

onMounted(load)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">STYLE LIBRARY</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">
          打卡素材
        </div>
        <div class="mt-4 font-14 leading-22 text-muted">
          服装与背景全场次共用；打卡时先选服装，再选背景
        </div>
      </div>
      <el-button type="primary" @click="openCreate">
        <span class="i-tabler-plus mr-4 font-16" />新增{{ kindLabel }}
      </el-button>
    </div>

    <div class="mt-16 flex items-center gap-8">
      <el-radio-group v-model="tab" class="admin-seg">
        <el-radio-button value="OUTFIT">服装</el-radio-button>
        <el-radio-button value="BACKGROUND">背景</el-radio-button>
      </el-radio-group>
      <span class="ml-8 font-12 leading-18 text-muted">
        停用后打卡机不再展示，已生成的海报保留
      </span>
    </div>

    <div v-loading="loading" class="card-base mt-16 px-24 py-16">
      <el-table :data="list" size="large" class="admin-table">
        <el-table-column label="图片" width="100">
          <template v-slot:default="{ row }">
            <img
              v-if="row.imageUrl"
              :src="row.imageUrl"
              class="h-72 w-54 rounded-6 object-cover"
              alt=""
            />
          </template>
        </el-table-column>
        <el-table-column label="名称" min-width="160">
          <template v-slot:default="{ row }">
            <div class="font-16 text-ink">{{ row.name }}</div>
          </template>
        </el-table-column>
        <el-table-column
          prop="prompt"
          label="AI 提示词"
          min-width="280"
          show-overflow-tooltip
        />
        <el-table-column label="排序" width="80" align="right">
          <template v-slot:default="{ row }">
            <span class="tabular-nums">{{ row.sort }}</span>
          </template>
        </el-table-column>
        <el-table-column label="启用" width="80" align="center">
          <template v-slot:default="{ row }">
            <el-switch :model-value="row.enabled" @change="toggle(row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="right">
          <template v-slot:default="{ row }">
            <div class="flex items-center justify-end gap-4 whitespace-nowrap">
              <el-button text @click="openEdit(row)">编辑</el-button>
              <el-button text type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div
        v-if="!loading && !list.length"
        class="py-40 text-center font-14 leading-22 text-muted"
      >
        还没有{{ kindLabel }}素材，点击右上角新增
      </div>
    </div>

    <el-dialog
      v-model="dialogOpen"
      :title="editing ? `编辑${kindLabel}` : `新增${kindLabel}`"
      width="620"
    >
      <el-form :model="form" label-width="96">
        <el-form-item label="素材类型">
          <span class="font-14 leading-22 text-ink">{{ kindLabel }}</span>
        </el-form-item>
        <el-form-item :label="`${kindLabel}名称`">
          <el-input v-model="form.name" maxlength="30" />
        </el-form-item>
        <el-form-item label="素材图片">
          <div class="flex items-center gap-16">
            <img
              v-if="editing?.imageUrl"
              :src="editing.imageUrl"
              class="h-72 w-54 rounded-6 object-cover"
              alt=""
            />
            <div>
              <el-upload
                :auto-upload="false"
                :show-file-list="false"
                :limit="1"
                accept="image/*"
                :on-change="onFileChange"
              >
                <el-button>选择图片</el-button>
              </el-upload>
              <div class="mt-4 font-12 leading-18 text-muted">
                {{
                  selectedFileName ||
                  (editing ? '不选则保留原图' : '支持 JPG / PNG')
                }}
              </div>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="AI 提示词">
          <el-input
            v-model="form.prompt"
            type="textarea"
            :rows="5"
            maxlength="600"
            placeholder="描述这套素材的材质、颜色与氛围，生成海报时一并交给 AI"
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">
          保存
        </el-button>
      </template>
    </el-dialog>
  </AdminShell>
</template>
