import { PageHeader } from '../components/common/PageHeader'
import { GateTables } from '../features/gates/GateTables'
import { useEdgeKiosks, useGates } from '../features/gates/useGates'

export function GatesPage() {
  const gatesQuery = useGates()
  const kiosksQuery = useEdgeKiosks()

  return (
    <>
      <PageHeader
        title="Gates"
        subtitle="Gate station registry and Edge Kiosk lane heartbeats"
      />
      <GateTables
        gates={gatesQuery.data?.data ?? []}
        gatesLoading={gatesQuery.isLoading}
        gatesError={gatesQuery.error}
        kiosks={kiosksQuery.data?.data ?? []}
        kiosksLoading={kiosksQuery.isLoading}
        kiosksError={kiosksQuery.error}
      />
    </>
  )
}
