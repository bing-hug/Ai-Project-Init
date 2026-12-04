const WEEKDAYS = ['日', '一', '二', '三', '四', '五', '六']

export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) {
    return ''
  }
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const pad = (value: number) => String(value).padStart(2, '0')
  return (
    date.getFullYear() +
    '-' +
    pad(date.getMonth() + 1) +
    '-' +
    pad(date.getDate()) +
    ' ' +
    pad(date.getHours()) +
    ':' +
    pad(date.getMinutes())
  )
}

export function formatTimeRange(startAt: string, endAt: string): string {
  const start = new Date(startAt)
  const end = new Date(endAt)
  const pad = (value: number) => String(value).padStart(2, '0')
  const sameDay =
    start.getFullYear() === end.getFullYear() &&
    start.getMonth() === end.getMonth() &&
    start.getDate() === end.getDate()
  const head =
    start.getFullYear() +
    ' 年 ' +
    (start.getMonth() + 1) +
    ' 月 ' +
    start.getDate() +
    ' 日 周' +
    WEEKDAYS[start.getDay()] +
    ' ' +
    pad(start.getHours()) +
    ':' +
    pad(start.getMinutes())
  if (sameDay) {
    return head + ' - ' + pad(end.getHours()) + ':' + pad(end.getMinutes())
  }
  return head + ' 至 ' + formatDateTime(endAt)
}

export function toLocalInput(iso: string | null | undefined): string {
  if (!iso) {
    return ''
  }
  const date = new Date(iso)
  const pad = (value: number) => String(value).padStart(2, '0')
  return (
    date.getFullYear() +
    '-' +
    pad(date.getMonth() + 1) +
    '-' +
    pad(date.getDate()) +
    'T' +
    pad(date.getHours()) +
    ':' +
    pad(date.getMinutes())
  )
}
