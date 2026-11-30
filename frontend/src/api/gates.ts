import { apiGet } from './client'

export type GateDirection = 'IN' | 'OUT'

export type GateStation = {
  id: string
  code: string
  name: string
  factoryCode: string
  direction: GateDirection
  active: boolean
}

export type EdgeHeartbeat = {
  kioskId: string
  factoryId: string
  gateId: string
  direction: GateDirection
  pendingEvents: number
  at: string
}

export function fetchGates() {
  return apiGet<GateStation[]>('/api/v1/gates')
}

export function fetchEdgeKiosks() {
  return apiGet<EdgeHeartbeat[]>('/api/v1/edge/kiosks')
}
