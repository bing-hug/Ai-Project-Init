<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { createGroup, fetchEvents, fetchPosters, removePoster } from '@/api/annual'
import type { EventItem, PosterItem } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'
import { copyText } from '@/utils/clipboard'
import AdminShell from './components/AdminShell.vue'
import EventPicker from './components/EventPicker.vue'
import TemplatePanel from './components/TemplatePanel.vue'

const route = useRoute()
const router = useRouter()
const events = ref<EventItem[]>([])
const eventId = ref(String(route.query.eventId || ''))
const tab = ref<'POSTER' | 'PHOTO' | 'GROUP' | 'TEMPLATE'>('POSTER')
const list = ref<PosterItem[]>([])
const loading = ref(false)
const generating = ref(false)
const aiDialog = ref(false)
const activeAi = ref<PosterItem | null>(null)

const currentEventName = computed(
  () => events.value.find((item) => item.id === eventId.value)?.name || '本场'
)

const aiJson = computed(() => {
  const input = activeAi.value?.aiInput
  if (!input) {
    return ''
  }
  return JSON.stringify(
    { prompt: input.prompt, styleKey: input.styleKey, template: input.template },
    null,
    2
  )
})

function openAi(item: PosterItem): void {
  activeAi.value = item
  aiDialog.value = true
}

async function copyTextOrToast(text: string, okText: string): Promise<void> {
  if (await copyText(text)) {
    ElMessage.success(okText)
  } else {
    ElMessage.error('复制失败，请手动选中复制')
  }
}

function copyPrompt(): void {
  void copyTextOrToast(activeAi.value?.aiInput?.prompt || '', '提示词已复制')
}

function copyJson(): void {
  void copyTextOrToast(aiJson.value, 'JSON 已复制')
}

async function downloadSource(): Promise<void> {
  const item = activeAi.value
  const url = item?.photoUrl
  if (!item || !url) {
    return
  }
  try {
    const response = await fetch(url)
    if (!response.ok) {
      throw new Error('下载失败')
    }
    const blob = await response.blob()
    const objectUrl = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = objectUrl
    link.download = '原图-' + item.id + '.jpg'
    link.click()
    setTimeout(() => URL.revokeObjectURL(objectUrl), 1000)
    ElMessage.success('原图已下载')
  } catch {
    ElMessage.error('下载失败，请右键图片另存')
  }
}

async function load(): Promise<void> {
  if (!eventId.value || tab.value === 'TEMPLATE') {
    return
  }
  loading.value = true
  try {
    const kind = tab.value
    list.value = await fetchPosters(eventId.value, kind)
  } finally {
    loading.value = false
  }
}

async function loadEvents(): Promise<void> {
  events.value = await fetchEvents()
  if (!eventId.value) {
    eventId.value = events.value[0]?.id || ''
  }
  await load()
}

async function remove(row: PosterItem): Promise<void> {
  try {
    await ElMessageBox.confirm('图片删除后不可恢复', '删除这张图', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  await removePoster(row.id)
  ElMessage.success('已删除')
  await load()
}

async function groupCreate(): Promise<void> {
  if (!eventId.value) {
    return
  }
  generating.value = true
  try {
    const result = await createGroup(eventId.value)
    ElMessage.success('已生成，共 ' + result.count + ' 张海报')
    tab.value = 'GROUP'
    await load()
  } finally {
    generating.value = false
  }
}

watch([eventId, tab], () => {
  if (eventId.value) {
    router.replace({ path: '/admin/posters', query: { eventId: eventId.value } })
  }
  void load()
})

onMounted(loadEvents)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">GALLERY</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">海报管理</div>
        <div class="mt-4 font-14 leading-22 text-muted">来宾打卡成品、原图与全场大合照</div>
      </div>
      <div class="flex items-center gap-12">
        <EventPicker v-model="eventId" :events="events" />
        <el-button class="btn-glow" type="primary" :loading="generating" @click="groupCreate">生成大合照</el-button>
      </div>
    </div>

    <div class="mt-16 flex items-center gap-8">
      <el-radio-group v-model="tab" class="admin-seg">
        <el-radio-button value="POSTER">成品海报</el-radio-button>
        <el-radio-button value="PHOTO">原图</el-radio-button>
        <el-radio-button value="GROUP">大合照</el-radio-button>
        <el-radio-button value="TEMPLATE">模板</el-radio-button>
      </el-radio-group>
    </div>

    <div class="mt-16">
      <TemplatePanel v-if="tab === 'TEMPLATE'" />

      <div v-else v-loading="loading" class="min-h-200">
        <div v-if="list.length" :class="tab === 'GROUP' ? 'grid grid-cols-2 gap-16' : 'grid grid-cols-5 gap-16'">
          <div v-for="item in list" :key="item.id" class="card-base overflow-hidden">
            <img
              v-if="tab === 'GROUP'"
              :src="item.url"
              alt="大合照"
              class="block h-auto w-full bg-[#071426]"
            />
            <el-image
              v-else
              :src="tab === 'PHOTO' ? item.photoUrl || item.url : item.url"
              :preview-src-list="[tab === 'PHOTO' ? item.photoUrl || item.url : item.url]"
              fit="contain"
              class="h-260 w-full bg-surface-mist"
              preview-teleported
            />
            <div class="px-12 py-8">
              <div class="flex items-center justify-between">
                <span class="font-12 tabular-nums text-muted">{{ formatDateTime(item.createdAt) }}</span>
                <el-button text type="danger" size="small" @click="remove(item)">删除</el-button>
              </div>
              <el-button
                v-if="item.aiInput"
                text
                type="primary"
                size="small"
                class="!px-0"
                @click="openAi(item)"
              >
                查看 AI 入参
              </el-button>
            </div>
          </div>
        </div>
        <div v-else class="card-base px-24 py-40 text-center">
          <div class="font-14 leading-22 text-ink">{{ currentEventName }}暂无图片</div>
          <div class="mt-6 font-12 leading-18 text-muted">
            海报和原图按场次分开，切换右上角场次查看
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="aiDialog" title="发给 AI 的数据" width="760px" append-to-body>
      <div class="font-12 leading-18 text-muted">
        这张海报生成时交给 AI 的提示词与原图，可直接复制到其他生图工具使用。
      </div>

      <div class="mt-16 flex items-center justify-between">
        <span class="font-13 font-semibold text-ink">提示词</span>
        <el-button text type="primary" size="small" @click="copyPrompt">复制提示词</el-button>
      </div>
      <el-input :model-value="activeAi?.aiInput?.prompt || ''" type="textarea" :rows="8" readonly />

      <div class="mt-16 flex items-center justify-between">
        <span class="font-13 font-semibold text-ink">原图</span>
        <span class="font-12 text-muted">右键图片 → 复制图片</span>
      </div>
      <div class="mt-8 flex justify-center rounded-8 border border-hairline bg-surface-mist p-8">
        <img
          v-if="activeAi?.photoUrl"
          :src="activeAi.photoUrl"
          class="max-h-240 w-auto max-w-full rounded-4 object-contain"
          alt="原图"
        />
      </div>

      <div class="mt-16 flex items-center justify-between">
        <span class="font-13 font-semibold text-ink">完整 JSON</span>
        <el-button text type="primary" size="small" @click="copyJson">复制 JSON</el-button>
      </div>
      <el-input
        :model-value="aiJson"
        type="textarea"
        :rows="10"
        readonly
        :input-style="{ fontFamily: 'ui-monospace, Consolas, monospace', fontSize: '12px' }"
      />

      <template #footer>
        <el-button v-if="activeAi?.aiInput?.image" @click="downloadSource">下载原图</el-button>
        <el-button @click="aiDialog = false">关闭</el-button>
        <el-button type="primary" @click="copyJson">复制 JSON</el-button>
      </template>
    </el-dialog>
  </AdminShell>
</template>


