<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { createEvent, updateEvent } from '@/api/annual'
import type { EventItem } from '@/types/annual'
import { toLocalInput } from '@/utils/datetime'

const props = defineProps<{ modelValue: boolean; event: EventItem | null }>()
const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'saved'): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})
const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive({
  name: '',
  startAt: '',
  endAt: '',
  themeText: '',
  logoUrl: '',
  bookingEnabled: true
})

const ended = computed(() => props.event?.status === 'ENDED')
const rules: FormRules = {
  name: [{ required: true, message: '请填写场次名称', trigger: 'blur' }],
  startAt: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endAt: [{ required: true, message: '请选择结束时间', trigger: 'change' }]
}

watch(
  () => props.modelValue,
  (open) => {
    if (!open) {
      return
    }
    const source = props.event
    form.name = source?.name || ''
    form.startAt = source ? toLocalInput(source.startAt) : ''
    form.endAt = source ? toLocalInput(source.endAt) : ''
    form.themeText = source?.themeText || ''
    form.logoUrl = source?.logoUrl || ''
    form.bookingEnabled = source ? source.bookingEnabled : true
  }
)

async function submit(): Promise<void> {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const payload = {
      id: props.event?.id,
      name: form.name.trim(),
      startAt: form.startAt,
      endAt: form.endAt,
      themeText: form.themeText.trim(),
      logoUrl: form.logoUrl.trim(),
      bookingEnabled: form.bookingEnabled
    }
    if (props.event) {
      await updateEvent(payload)
    } else {
      await createEvent(payload)
    }
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="event ? '编辑场次' : '新建场次'"
    width="620"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="96">
      <el-form-item label="场次名称" prop="name">
        <el-input
          v-model="form.name"
          maxlength="40"
          placeholder="请输入场次名称"
        />
      </el-form-item>
      <el-form-item label="开始时间" prop="startAt">
        <el-date-picker
          v-model="form.startAt"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="选择开始时间"
          :show-now="false"
          :disabled="ended"
          class="w-full"
        />
      </el-form-item>
      <el-form-item label="结束时间" prop="endAt">
        <el-date-picker
          v-model="form.endAt"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="选择结束时间"
          :show-now="false"
          :disabled="ended"
          class="w-full"
        />
      </el-form-item>
      <el-form-item label="主题文案">
        <el-input
          v-model="form.themeText"
          maxlength="20"
          placeholder="请输入主题文案"
        />
      </el-form-item>
      <el-form-item label="年会标识">
        <el-input
          v-model="form.logoUrl"
          maxlength="200"
          placeholder="请输入主题标识"
        />
      </el-form-item>
      <el-form-item label="开放预约">
        <el-switch v-model="form.bookingEnabled" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit"
        >保存</el-button
      >
    </template>
  </el-dialog>
</template>
