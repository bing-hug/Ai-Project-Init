import type { LocalBooking } from '@/types/annual'

const PREFIX = 'annual-meeting-booking-'

export function readLocalBooking(eventId: string): LocalBooking | null {
  const raw = localStorage.getItem(PREFIX + eventId)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as LocalBooking
  } catch {
    return null
  }
}

export function saveLocalBooking(eventId: string, booking: LocalBooking): void {
  localStorage.setItem(PREFIX + eventId, JSON.stringify(booking))
}

export function clearLocalBooking(eventId: string): void {
  localStorage.removeItem(PREFIX + eventId)
}
