import QrCodeScannerIcon from '@mui/icons-material/QrCodeScanner'
import {
  Alert,
  Button,
  Card,
  CardContent,
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { useState, type FormEvent } from 'react'
import { fetchQrToken } from '../../api/attendance'
import type { Employee } from '../../api/employees'
import type { GateStation } from '../../api/gates'
import { formatApiError, formatTimestamp, useSubmitScan } from './useAttendance'

type Props = {
  employees: Employee[]
  gates: GateStation[]
}

export function AttendanceScanForm({ employees, gates }: Props) {
  const [quickEmployeeCode, setQuickEmployeeCode] = useState('')
  const [gateCode, setGateCode] = useState('')
  const [qrPayload, setQrPayload] = useState('')
  const [fillError, setFillError] = useState<string | null>(null)
  const [filling, setFilling] = useState(false)

  const scanMutation = useSubmitScan()

  const activeEmployees = employees.filter((employee) => employee.active)
  const activeGates = gates.filter((gate) => gate.active)
  const effectiveEmployeeCode = quickEmployeeCode || activeEmployees[0]?.employeeCode || ''
  const effectiveGateCode = gateCode || activeGates[0]?.code || ''

  const handleFetchFreshQr = async () => {
    if (!effectiveEmployeeCode) {
      return
    }
    setFilling(true)
    setFillError(null)
    try {
      const response = await fetchQrToken(effectiveEmployeeCode, 'edge')
      setQrPayload(response.data.qrPayload)
    } catch (error) {
      setFillError(formatApiError(error))
    } finally {
      setFilling(false)
    }
  }

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault()
    if (!qrPayload.trim() || !effectiveGateCode) {
      return
    }
    scanMutation.mutate({
      qrPayload: qrPayload.trim(),
      gateCode: effectiveGateCode,
    })
  }

  const scanResult = scanMutation.data?.data

  return (
    <Card variant="outlined">
      <CardContent>
        <Stack component="form" spacing={2} onSubmit={handleSubmit}>
          <Typography variant="h6">Live Gate Scan Simulator</Typography>
          <Typography variant="body2" color="text.secondary">
            Submit a signed Dynamic QR payload to test gate unlock, replay detection (409),
            anti-passback (409), or expired tokens (401).
          </Typography>

          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ alignItems: { sm: 'center' } }}>
            <FormControl size="small" sx={{ minWidth: 240 }}>
              <InputLabel id="scan-quick-emp-label">Quick-fill Employee QR</InputLabel>
              <Select
                labelId="scan-quick-emp-label"
                label="Quick-fill Employee QR"
                value={effectiveEmployeeCode}
                onChange={(event) => setQuickEmployeeCode(event.target.value)}
                disabled={activeEmployees.length === 0}
              >
                {activeEmployees.map((employee) => (
                  <MenuItem key={employee.id} value={employee.employeeCode}>
                    {employee.employeeCode} — {employee.fullName}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>

            <Button
              variant="outlined"
              onClick={() => void handleFetchFreshQr()}
              disabled={!effectiveEmployeeCode || filling}
            >
              {filling ? 'Fetching QR…' : 'Fetch Fresh QR'}
            </Button>

            <FormControl size="small" sx={{ minWidth: 260 }}>
              <InputLabel id="scan-gate-label">Gate Station</InputLabel>
              <Select
                labelId="scan-gate-label"
                label="Gate Station"
                value={effectiveGateCode}
                onChange={(event) => setGateCode(event.target.value)}
                disabled={activeGates.length === 0}
              >
                {activeGates.map((gate) => (
                  <MenuItem key={gate.id} value={gate.code}>
                    {gate.code} ({gate.direction} — {gate.factoryCode})
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Stack>

          <TextField
            label="QR Payload"
            placeholder="v1|EMP001|..."
            value={qrPayload}
            onChange={(event) => setQrPayload(event.target.value)}
            multiline
            minRows={2}
            fullWidth
            slotProps={{
              input: {
                sx: { fontFamily: 'monospace', fontSize: '0.85rem' },
              },
            }}
          />

          <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
            <Button
              type="submit"
              variant="contained"
              startIcon={<QrCodeScannerIcon />}
              disabled={!qrPayload.trim() || !effectiveGateCode || scanMutation.isPending}
            >
              {scanMutation.isPending ? 'Scanning…' : 'Scan & Unlock Gate'}
            </Button>
          </Stack>

          {fillError ? <Alert severity="error">{fillError}</Alert> : null}

          {scanMutation.error ? (
            <Alert severity="error">{formatApiError(scanMutation.error)}</Alert>
          ) : null}

          {scanResult ? (
            <Alert severity="success">
              <strong>{scanResult.status}</strong> ({scanResult.direction}) — {scanResult.employeeCode} (
              {scanResult.employeeName}) at {scanResult.gateCode} · Turnstile unlocked:{' '}
              {scanResult.turnstileOpened ? 'YES' : 'NO'} · tx: {scanResult.transactionId} ·{' '}
              {formatTimestamp(scanResult.occurredAt)}
            </Alert>
          ) : null}
        </Stack>
      </CardContent>
    </Card>
  )
}
