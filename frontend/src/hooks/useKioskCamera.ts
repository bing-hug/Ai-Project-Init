export function useKioskCamera(onShot: (blob: Blob, filename: string) => void) {
  const videoRef = ref<HTMLVideoElement>()
  const cameraError = ref('')
  const countdown = ref(0)
  const countdownActive = ref(false)

  let stream: MediaStream | null = null
  let countdownTimer: number | undefined

  function stopCamera(): void {
    stream?.getTracks().forEach((track) => track.stop())
    stream = null
  }

  function clearCountdown(): void {
    if (countdownTimer !== undefined) {
      window.clearInterval(countdownTimer)
      countdownTimer = undefined
    }
    countdownActive.value = false
    countdown.value = 0
  }

  async function startCamera(): Promise<void> {
    cameraError.value = ''
    stopCamera()
    if (!navigator.mediaDevices?.getUserMedia) {
      cameraError.value = '浏览器没有提供摄像头接口'
      return
    }
    try {
      stream = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: 'user',
          width: { ideal: 1080 },
          height: { ideal: 1440 },
          aspectRatio: { ideal: 3 / 4 }
        },
        audio: false
      })
      await nextTick()
      if (videoRef.value) {
        videoRef.value.srcObject = stream
        await videoRef.value.play()
      }
    } catch {
      cameraError.value = '摄像头未就绪，请允许浏览器使用摄像头'
    }
  }

  async function captureFrame(): Promise<void> {
    const video = videoRef.value
    if (!video || !video.videoWidth || !video.videoHeight) {
      cameraError.value = '摄像头画面还没准备好，请稍后重试'
      return
    }
    const canvas = document.createElement('canvas')
    canvas.width = video.videoWidth
    canvas.height = video.videoHeight
    const context = canvas.getContext('2d')
    if (!context) {
      cameraError.value = '无法读取摄像头画面'
      return
    }
    // 预览是镜像的，成片也按预览方向保存，避免拍完左右相反
    context.translate(canvas.width, 0)
    context.scale(-1, 1)
    context.drawImage(video, 0, 0, canvas.width, canvas.height)

    const blob = await new Promise<Blob | null>((resolve) =>
      canvas.toBlob(resolve, 'image/jpeg', 0.92)
    )
    if (!blob) {
      cameraError.value = '拍照失败，请再试一次'
      return
    }
    onShot(blob, 'camera.jpg')
  }

  async function startCountdown(): Promise<void> {
    if (countdownActive.value) {
      return
    }
    if (!stream) {
      await startCamera()
      if (!stream) {
        return
      }
    }
    countdownActive.value = true
    countdown.value = 5
    countdownTimer = window.setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0) {
        clearCountdown()
        void captureFrame()
      }
    }, 1000)
  }

  function cancelCountdown(): void {
    clearCountdown()
  }

  const setVideoRef = (el: unknown): void => {
    videoRef.value = (el as HTMLVideoElement | undefined) ?? undefined
  }

  function dispose(): void {
    clearCountdown()
    stopCamera()
  }

  return {
    videoRef,
    setVideoRef,
    cameraError,
    countdown,
    countdownActive,
    stopCamera,
    clearCountdown,
    startCamera,
    captureFrame,
    startCountdown,
    cancelCountdown,
    dispose
  }
}
