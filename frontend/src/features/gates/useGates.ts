import { useQuery } from '@tanstack/react-query'
import { fetchEdgeKiosks, fetchGates } from '../../api/gates'

export function useGates() {
  return useQuery({
    queryKey: ['gates'],
    queryFn: fetchGates,
  })
}

export function useEdgeKiosks() {
  return useQuery({
    queryKey: ['edge-kiosks'],
    queryFn: fetchEdgeKiosks,
    refetchInterval: 10_000,
  })
}
