import { Html5Qrcode, Html5QrcodeSupportedFormats } from 'html5-qrcode'
import { describeCameraError } from './checkinCameraText'

const READER_ID = 'checkin-reader'

function createScanner(readerId: string): Html5Qrcode {
  return new Html5Qrcode(readerId, {
    verbose: false,
    formatsToSupport: [Html5QrcodeSupportedFormats.QR_CODE],
    useBarCodeDetectorIfSupported: false
  })
}

export function useCheckinCamera(
  onDecode: (code: string) => Promise<void> | void
) {
  const cameraReady = ref(false)
  const cameraFailed = ref(false)
  const cameraError = ref('')
  const cameraRetryable = ref(true)

  let scanner: Html5Qrcode | null = null
  let starting = false
  let pausedForResult = false
  let lastScannedCode = ''
  let lastScannedAt = 0

  function handleDecoded(decodedText: string): void {
    cameraReady.value = true
    const now = Date.now()
    if (decodedText === lastScannedCode && now - lastScannedAt < 5000) {
      return
    }
    lastScannedCode = decodedText
    lastScannedAt = now
    onDecode(decodedText)
  }

  async function stopScanner(): Promise<void> {
    if (!scanner) {
      return
    }
    const current = scanner
    scanner = null
    try {
      await current.stop()
    } catch {
      // 未开始扫描时 stop 会报错，忽略即可
    }
    try {
      current.clear()
    } catch {
      // 元素已清理时忽略
    }
  }

  async function startCamera(): Promise<void> {
    await nextTick()
    if (starting || cameraReady.value || scanner?.isScanning) {
      return
    }
    starting = true
    cameraFailed.value = false
    cameraError.value = ''
    cameraRetryable.value = true
    await stopScanner()

    const config = {
      fps: 10,
      qrbox: (width: number, height: number) => {
        const size = Math.floor(Math.min(width, height) * 0.86)
        return { width: size, height: size }
      },
      aspectRatio: 1,
      disableFlip: false
    }
    const onScanError = (): void => {
      // 没识别到二维码时库会持续回调，这里不做处理
    }

    try {
      scanner = createScanner(READER_ID)
      try {
        await scanner.start(
          { facingMode: 'environment' },
          config,
          handleDecoded,
          onScanError
        )
      } catch (error) {
        const text = String(error)
        if (!/OverconstrainedError|NotFoundError|constraint/i.test(text)) {
          throw error
        }
        // 设备没有后置摄像头时退回默认摄像头
        await scanner.start(
          { facingMode: 'user' },
          config,
          handleDecoded,
          onScanError
        )
      }
      cameraReady.value = true
    } catch (error) {
      console.warn('[核销] 摄像头启动失败', error)
      await stopScanner()
      cameraReady.value = false
      cameraFailed.value = true
      cameraRetryable.value = !!navigator.mediaDevices?.getUserMedia
      cameraError.value = describeCameraError(error)
    } finally {
      starting = false
    }
  }

  function pauseAfterResult(): void {
    if (scanner?.isScanning) {
      try {
        scanner.pause(false)
        pausedForResult = true
      } catch {
        pausedForResult = false
      }
    }
  }

  function resumeCamera(): void {
    if (pausedForResult && scanner) {
      pausedForResult = false
      try {
        scanner.resume()
        return
      } catch {
        void startCamera()
        return
      }
    }
    if (!scanner || !scanner.isScanning) {
      void startCamera()
    }
  }

  function dispose(): void {
    void stopScanner()
  }

  return {
    cameraReady,
    cameraFailed,
    cameraError,
    cameraRetryable,
    startCamera,
    pauseAfterResult,
    resumeCamera,
    dispose
  }
}
