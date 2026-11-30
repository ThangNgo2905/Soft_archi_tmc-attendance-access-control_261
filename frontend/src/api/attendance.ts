import { apiGet, apiPost } from './client'

export type QrTokenFormat = 'EDGE_V1' | 'JSON'
export type QrFormatParam = 'edge' | 'json'
export type AttendanceDirection = 'IN' | 'OUT'
export type AttendanceStatus = 'GRANTED' | 'SYNCED_OFFLINE'

export type IssuedQrToken = {
  employeeCode: string
  fullName: string
  factoryCode: string
  qrPayload: string
  jsonQrPayload: string
  format: QrTokenFormat
  keyId: string
  issuedAt: string
  expiresAt: string
  ttlSeconds: number
}

export type AttendanceEventView = {
  id: string
  transactionId: string
  employeeId: string
  employeeCode: string | null
  employeeName: string | null
  gateId: string
  gateCode: string | null
  gateName: string | null
  factoryCode: string | null
  direction: AttendanceDirection
  status: AttendanceStatus
  occurredAt: string
}

export type ScanRequestPayload = {
  qrPayload: string
  gateCode: string
}

export type ScanResult = {
  transactionId: string
  employeeCode: string
  employeeName: string
  gateCode: string
  factoryCode: string
  direction: AttendanceDirection
  status: AttendanceStatus
  turnstileOpened: boolean
  occurredAt: string
}

export function fetchQrToken(employeeCode: string, format: QrFormatParam = 'edge') {
  const search = new URLSearchParams({ employeeCode, format })
  return apiGet<IssuedQrToken>(`/api/v1/attendance/qr-token?${search.toString()}`)
}

export function fetchAttendanceEvents(params?: { limit?: number; employeeCode?: string }) {
  const search = new URLSearchParams()
  search.set('limit', String(params?.limit ?? 50))
  if (params?.employeeCode && params.employeeCode.trim().length > 0) {
    search.set('employeeCode', params.employeeCode.trim())
  }
  return apiGet<AttendanceEventView[]>(`/api/v1/attendance/events?${search.toString()}`)
}

export function submitAttendanceScan(payload: ScanRequestPayload) {
  return apiPost<ScanResult>('/api/v1/attendance/scan', payload)
}
