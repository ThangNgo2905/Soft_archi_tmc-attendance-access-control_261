import ContentCopyIcon from '@mui/icons-material/ContentCopy'
import RefreshIcon from '@mui/icons-material/Refresh'
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  FormControl,
  InputLabel,
  LinearProgress,
  MenuItem,
  Select,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { QRCodeSVG } from 'qrcode.react'
import { useEffect, useRef, useState } from 'react'
import type { QrFormatParam } from '../../api/attendance'
import type { Employee } from '../../api/employees'
import { formatApiError, formatTimestamp, useQrToken } from './useAttendance'

type Props = {
  employees: Employee[]
  selectedEmployeeCode: string
  onSelectEmployeeCode: (employeeCode: string) => void
}

export function DynamicQrCard({
  employees,
  selectedEmployeeCode,
  onSelectEmployeeCode,
}: Props) {
  const [format, setFormat] = useState<QrFormatParam>('edge')
  const [nowMs, setNowMs] = useState(() => Date.now())
  const [copied, setCopied] = useState(false)
  const autoRefetchedTokenRef = useRef<string | null>(null)

  const qrQuery = useQrToken(selectedEmployeeCode, format)
  const token = qrQuery.data?.data

  useEffect(() => {
    const timer = window.setInterval(() => {
      setNowMs(Date.now())
    }, 500)
    return () => window.clearInterval(timer)
  }, [])

  const expiresAtMs = token ? new Date(token.expiresAt).getTime() : 0
  const ttlMs = token ? Math.max(token.ttlSeconds * 1000, 1000) : 30_000
  const remainingMs = token ? Math.max(0, expiresAtMs - nowMs) : 0
  const remainingSeconds = Math.ceil(remainingMs / 1000)
  const progressPct = token ? Math.min(100, Math.max(0, (remainingMs / ttlMs) * 100)) : 0

  useEffect(() => {
    if (!token || remainingMs > 0 || qrQuery.isFetching) {
      return
    }
    const tokenKey = `${token.employeeCode}:${token.issuedAt}:${token.format}`
    if (autoRefetchedTokenRef.current === tokenKey) {
      return
    }
    autoRefetchedTokenRef.current = tokenKey
    void qrQuery.refetch()
  }, [token, remainingMs, qrQuery])

  const handleCopy = () => {
    if (!token || !navigator.clipboard) {
      return
    }
    void navigator.clipboard.writeText(token.qrPayload).then(() => {
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    })
  }

  return (
    <Card variant="outlined">
      <CardContent>
        <Stack spacing={3}>
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            sx={{ alignItems: { sm: 'center' } }}
          >
            <FormControl size="small" sx={{ minWidth: 260 }}>
              <InputLabel id="qr-employee-label">Employee</InputLabel>
              <Select
                labelId="qr-employee-label"
                label="Employee"
                value={selectedEmployeeCode}
                onChange={(event) => onSelectEmployeeCode(event.target.value)}
                disabled={employees.length === 0}
              >
                {employees.map((employee) => (
                  <MenuItem key={employee.id} value={employee.employeeCode}>
                    {employee.employeeCode} — {employee.fullName} ({employee.factoryCode})
                  </MenuItem>
                ))}
              </Select>
            </FormControl>

            <FormControl size="small" sx={{ minWidth: 200 }}>
              <InputLabel id="qr-format-label">Token Format</InputLabel>
              <Select
                labelId="qr-format-label"
                label="Token Format"
                value={format}
                onChange={(event) => setFormat(event.target.value as QrFormatParam)}
              >
                <MenuItem value="edge">Edge v1 (Kiosk &amp; Core)</MenuItem>
                <MenuItem value="json">JSON (Canonical)</MenuItem>
              </Select>
            </FormControl>

            <Button
              variant="outlined"
              startIcon={<RefreshIcon />}
              onClick={() => void qrQuery.refetch()}
              disabled={!selectedEmployeeCode || qrQuery.isFetching}
            >
              Refresh QR
            </Button>
          </Stack>

          {!selectedEmployeeCode ? (
            <Alert severity="info">Select an active employee to issue a Dynamic QR token.</Alert>
          ) : qrQuery.isLoading ? (
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
              <CircularProgress size={22} />
              <span>Generating signed HMAC-SHA256 QR token…</span>
            </Stack>
          ) : qrQuery.error ? (
            <Alert severity="error">{formatApiError(qrQuery.error)}</Alert>
          ) : token ? (
            <Stack
              direction={{ xs: 'column', md: 'row' }}
              spacing={3}
              sx={{ alignItems: { xs: 'center', md: 'flex-start' } }}
            >
              <Box
                sx={{
                  p: 2,
                  bgcolor: '#ffffff',
                  border: '1px solid',
                  borderColor: 'divider',
                  borderRadius: 2,
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  gap: 1.5,
                  minWidth: 256,
                }}
              >
                <QRCodeSVG value={token.qrPayload} size={220} level="M" includeMargin />
                <Box sx={{ width: '100%' }}>
                  <Stack direction="row" sx={{ mb: 0.5, justifyContent: 'space-between' }}>
                    <Typography variant="caption" color="text.secondary">
                      Auto-refresh countdown
                    </Typography>
                    <Typography variant="caption" sx={{ fontWeight: 700 }}>
                      {remainingSeconds > 0 ? `${remainingSeconds}s` : 'Refreshing…'}
                    </Typography>
                  </Stack>
                  <LinearProgress
                    variant="determinate"
                    value={progressPct}
                    color={remainingSeconds <= 5 ? 'warning' : 'primary'}
                  />
                </Box>
              </Box>

              <Stack spacing={2} sx={{ flexGrow: 1, width: '100%' }}>
                <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
                  <Chip label={`${token.employeeCode} — ${token.fullName}`} color="primary" />
                  <Chip label={`Factory: ${token.factoryCode}`} />
                  <Chip label={`Format: ${token.format}`} color="secondary" />
                  <Chip label={`Key: ${token.keyId}`} variant="outlined" />
                  <Chip label={`TTL: ${token.ttlSeconds}s`} variant="outlined" />
                </Stack>

                <Typography variant="body2" color="text.secondary">
                  Issued: {formatTimestamp(token.issuedAt)} · Expires: {formatTimestamp(token.expiresAt)}
                </Typography>

                <TextField
                  label="Signed QR Payload"
                  value={token.qrPayload}
                  multiline
                  minRows={2}
                  fullWidth
                  slotProps={{
                    input: {
                      readOnly: true,
                      sx: { fontFamily: 'monospace', fontSize: '0.85rem' },
                    },
                  }}
                />

                <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
                  <Button
                    variant="contained"
                    startIcon={<ContentCopyIcon />}
                    onClick={handleCopy}
                  >
                    {copied ? 'Copied!' : 'Copy QR Payload'}
                  </Button>
                  <Typography variant="caption" color="text.secondary">
                    HMAC signature &amp; nonce issued server-side (zero browser secrets).
                  </Typography>
                </Stack>
              </Stack>
            </Stack>
          ) : null}
        </Stack>
      </CardContent>
    </Card>
  )
}
