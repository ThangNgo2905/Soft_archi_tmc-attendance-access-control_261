import {
  Alert,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import type { EdgeHeartbeat, GateStation } from '../../api/gates'

type Props = {
  gates: GateStation[]
  gatesLoading: boolean
  gatesError: Error | null
  kiosks: EdgeHeartbeat[]
  kiosksLoading: boolean
  kiosksError: Error | null
}

export function GateTables({
  gates,
  gatesLoading,
  gatesError,
  kiosks,
  kiosksLoading,
  kiosksError,
}: Props) {
  return (
    <Stack spacing={3}>
      <Card variant="outlined">
        <CardContent>
          <Typography variant="h6" gutterBottom>
            Configured Gate Stations
          </Typography>
          {gatesLoading ? (
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
              <CircularProgress size={20} />
              <span>Loading gate stations…</span>
            </Stack>
          ) : gatesError ? (
            <Alert severity="error">Failed to load gates: {gatesError.message}</Alert>
          ) : gates.length === 0 ? (
            <Alert severity="info">No gate stations registered.</Alert>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Gate Code</TableCell>
                    <TableCell>Name</TableCell>
                    <TableCell>Factory</TableCell>
                    <TableCell>Direction</TableCell>
                    <TableCell>Status</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {gates.map((gate) => (
                    <TableRow key={gate.id} hover>
                      <TableCell sx={{ fontFamily: 'monospace', fontWeight: 600 }}>
                        {gate.code}
                      </TableCell>
                      <TableCell>{gate.name}</TableCell>
                      <TableCell>{gate.factoryCode}</TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={gate.direction}
                          color={gate.direction === 'IN' ? 'primary' : 'secondary'}
                        />
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={gate.active ? 'Active' : 'Inactive'}
                          color={gate.active ? 'success' : 'default'}
                        />
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </CardContent>
      </Card>

      <Card variant="outlined">
        <CardContent>
          <Typography variant="h6" gutterBottom>
            Edge Kiosk Heartbeats
          </Typography>
          {kiosksLoading ? (
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
              <CircularProgress size={20} />
              <span>Loading Edge Kiosk heartbeats…</span>
            </Stack>
          ) : kiosksError ? (
            <Alert severity="error">Failed to load Edge Kiosks: {kiosksError.message}</Alert>
          ) : kiosks.length === 0 ? (
            <Alert severity="info">
              No Edge Kiosk heartbeat reported yet. Kiosks appear once connected to Core.
            </Alert>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Kiosk ID</TableCell>
                    <TableCell>Factory</TableCell>
                    <TableCell>Gate ID</TableCell>
                    <TableCell>Direction</TableCell>
                    <TableCell>Pending Outbox</TableCell>
                    <TableCell>Last Heartbeat</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {kiosks.map((kiosk) => (
                    <TableRow key={kiosk.kioskId} hover>
                      <TableCell sx={{ fontFamily: 'monospace', fontWeight: 600 }}>
                        {kiosk.kioskId}
                      </TableCell>
                      <TableCell>{kiosk.factoryId}</TableCell>
                      <TableCell sx={{ fontFamily: 'monospace' }}>{kiosk.gateId}</TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={kiosk.direction}
                          color={kiosk.direction === 'IN' ? 'primary' : 'secondary'}
                        />
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={`${kiosk.pendingEvents} pending`}
                          color={kiosk.pendingEvents === 0 ? 'success' : 'warning'}
                        />
                      </TableCell>
                      <TableCell>{new Date(kiosk.at).toLocaleString()}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </CardContent>
      </Card>
    </Stack>
  )
}
