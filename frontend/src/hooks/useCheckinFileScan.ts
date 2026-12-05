import { Html5Qrcode, Html5QrcodeSupportedFormats } from 'html5-qrcode'
import { ElMessage } from 'element-plus'

const FILE_READER_ID = 'checkin-file-reader'

export function useCheckinFileScan(
  onDecode: (code: string) => Promise<void> | void
) {
  const photoBusy = ref(false)
  const fileInput = ref<HTMLInputElement>()
  let fileScanner: Html5Qrcode | null = null

  const setFileRef = (el: unknown): void => {
    fileInput.value = (el as HTMLInputElement | undefined) ?? undefined
  }

  function pickPhoto(): void {
    fileInput.value?.click()
  }

  async function onPhotoPicked(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement
    const file = input.files?.[0]
    input.value = ''
    if (!file || photoBusy.value) {
      return
    }
    photoBusy.value = true
    try {
      await nextTick()
      if (!fileScanner) {
        fileScanner = new Html5Qrcode(FILE_READER_ID, {
          verbose: false,
          formatsToSupport: [Html5QrcodeSupportedFormats.QR_CODE],
          useBarCodeDetectorIfSupported: false
        })
      }
      const decodedText = await fileScanner.scanFile(file, false)
      await onDecode(decodedText)
    } catch (error) {
      console.warn('[核销] 图片二维码识别失败', error)
      ElMessage.error('没有识别到二维码，请对准二维码重拍')
    } finally {
      try {
        fileScanner?.clear()
      } catch {
        // 忽略清理异常
      }
      fileScanner = null
      photoBusy.value = false
    }
  }

  function dispose(): void {
    try {
      fileScanner?.clear()
    } catch {
      // 忽略清理异常
    }
    fileScanner = null
  }

  return { photoBusy, setFileRef, pickPhoto, onPhotoPicked, dispose }
}
