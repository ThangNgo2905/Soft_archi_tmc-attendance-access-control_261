import QrCode2Icon from '@mui/icons-material/QrCode2'
import QrCodeScannerIcon from '@mui/icons-material/QrCodeScanner'
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Stack,
  Typography,
} from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { Link as RouterLink } from 'react-router-dom'
import { getApiBaseUrl } from '../api/client'
import { fetchMeta } from '../api/meta'
import { PageHeader } from '../components/common/PageHeader'
import { useAttendanceEvents } from '../features/attendance/useAttendance'
import { useEmployees } from '../features/employees/useEmployees'
import { useEdgeKiosks, useGates } from '../features/gates/useGates'

export function DashboardPage() {
  const metaQuery = useQuery({
    queryKey: ['meta'],
    queryFn: fetchMeta,
    retry: false,
  })
  const employeesQuery = useEmployees()
  const gatesQuery = useGates()
  const kiosksQuery = useEdgeKiosks()
  const eventsQuery = useAttendanceEvents(undefined, 50)

  const summaryCards = [
    {
      label: 'Employees',
      value: employeesQuery.isLoading ? '…' : String(employeesQuery.data?.data.length ?? 0),
      hint: 'Seeded / active identities',
    },
    {
      label: 'Gate Stations',
      value: gatesQuery.isLoading ? '…' : String(gatesQuery.data?.data.length ?? 0),
      hint: 'Binh Duong & Long An lanes',
    },
    {
      label: 'Edge Kiosks',
      value: kiosksQuery.isLoading ? '…' : String(kiosksQuery.data?.data.length ?? 0),
      hint: 'Registered heartbeat lanes',
    },
    {
      label: 'Recent Events',
      value: eventsQuery.isLoading ? '…' : String(eventsQuery.data?.data.length ?? 0),
      hint: 'Latest append-only attendance logs',
    },
  ]

  return (
    <>
      <PageHeader
        title="Dashboard"
        subtitle="TMC Manufacturing — Binh Duong & Long An factories"
      />
      <Stack spacing={3}>
        <Stack spacing={1.5}>
          <Typography variant="body1">
            Web portal connected to TMC AAC Core Backend for Dynamic QR issuance, gate access control,
            and Edge Kiosk synchronization monitoring.
          </Typography>
          <Typography variant="body2" color="text.secondary">
            API base: {getApiBaseUrl()}
          </Typography>
          {metaQuery.isLoading ? <Alert severity="info">Loading API metadata…</Alert> : null}
          {metaQuery.isError ? (
            <Alert severity="warning">
              Backend not reachable yet. Start Compose or run the API on port 8080.
            </Alert>
          ) : null}
          {metaQuery.data ? (
            <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
              <Chip label={metaQuery.data.data.name} color="primary" />
              <Chip label={metaQuery.data.data.version} />
              <Chip label={metaQuery.data.data.phase} color="secondary" />
            </Stack>
          ) : null}
        </Stack>

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', md: 'repeat(4, 1fr)' },
            gap: 2,
          }}
        >
          {summaryCards.map((card) => (
            <Card key={card.label} variant="outlined">
              <CardContent>
                <Typography variant="overline" color="text.secondary">
                  {card.label}
                </Typography>
                <Typography variant="h4" sx={{ my: 0.5 }}>
                  {card.value}
                </Typography>
                <Typography variant="caption" color="text.secondary">
                  {card.hint}
                </Typography>
              </CardContent>
            </Card>
          ))}
        </Box>

        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
          <Button
            variant="contained"
            startIcon={<QrCode2Icon />}
            component={RouterLink}
            to="/my-qr"
          >
            Open My QR (30s Dynamic Token)
          </Button>
          <Button
            variant="outlined"
            startIcon={<QrCodeScannerIcon />}
            component={RouterLink}
            to="/attendance"
          >
            Open Attendance &amp; Scan Simulator
          </Button>
        </Stack>
      </Stack>
    </>
  )
}
