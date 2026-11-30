const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? ''

export type ApiResponse<T> = {
  success: boolean
  message: string | null
  data: T
}

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function requestJson<T>(path: string, init?: RequestInit): Promise<ApiResponse<T>> {
  const response = await fetch(`${API_BASE_URL}${path}`, init)
  if (!response.ok) {
    let message = `HTTP ${response.status}`
    try {
      const errorBody = (await response.json()) as Partial<ApiResponse<unknown>>
      if (typeof errorBody.message === 'string' && errorBody.message.trim().length > 0) {
        message = errorBody.message
      }
    } catch {
      // Ignore non-JSON error payloads and keep HTTP status fallback.
    }
    throw new ApiError(response.status, message)
  }
  return response.json() as Promise<ApiResponse<T>>
}

export function apiGet<T>(path: string): Promise<ApiResponse<T>> {
  return requestJson<T>(path)
}

export function apiPost<T>(path: string, body: unknown): Promise<ApiResponse<T>> {
  return requestJson<T>(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}

export function getApiBaseUrl(): string {
  return API_BASE_URL || '(same origin / proxy)'
}
