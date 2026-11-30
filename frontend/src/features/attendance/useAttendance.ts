import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError } from '../../api/client'
import {
  fetchAttendanceEvents,
  fetchQrToken,
  submitAttendanceScan,
  type QrFormatParam,
} from '../../api/attendance'

export function useQrToken(employeeCode: string, format: QrFormatParam) {
  return useQuery({
    queryKey: ['qr-token', employeeCode, format],
    queryFn: () => fetchQrToken(employeeCode, format),
    enabled: employeeCode.trim().length > 0,
    refetchInterval: 30_000,
    staleTime: 0,
  })
}

export function useAttendanceEvents(employeeCode?: string, limit = 50) {
  return useQuery({
    queryKey: ['attendance-events', employeeCode ?? '', limit],
    queryFn: () => fetchAttendanceEvents({ limit, employeeCode }),
    refetchInterval: 10_000,
  })
}

export function useSubmitScan() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: submitAttendanceScan,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['attendance-events'] })
    },
  })
}

export function formatApiError(error: unknown): string {
  if (error instanceof ApiError) {
    return `HTTP ${error.status} — ${error.message}`
  }
  if (error instanceof Error) {
    return error.message
  }
  return 'Unexpected error'
}

export function formatTimestamp(iso: string): string {
  const date = new Date(iso)
  return Number.isNaN(date.getTime()) ? iso : date.toLocaleString()
}
