import RefreshIcon from '@mui/icons-material/Refresh'
import {
  Alert,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material'
import { useState } from 'react'
import type { Employee } from '../../api/employees'
import { formatApiError, formatTimestamp, useAttendanceEvents } from './useAttendance'

type Props = {
  employees: Employee[]
}

export function AttendanceEventsTable({ employees }: Props) {
  const [filterEmployeeCode, setFilterEmployeeCode] = useState('')
  const eventsQuery = useAttendanceEvents(filterEmployeeCode || undefined, 50)
  const events = eventsQuery.data?.data ?? []

  return (
    <Card variant="outlined">
      <CardContent>
        <Stack spacing={2}>
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' } }}
          >
            <Typography variant="h6">Recent Attendance Events</Typography>

            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
              <FormControl size="small" sx={{ minWidth: 220 }}>
                <InputLabel id="events-filter-emp-label">Filter by Employee</InputLabel>
                <Select
                  labelId="events-filter-emp-label"
                  label="Filter by Employee"
                  value={filterEmployeeCode}
                  onChange={(event) => setFilterEmployeeCode(event.target.value)}
                >
                  <MenuItem value="">All employees</MenuItem>
                  {employees.map((employee) => (
                    <MenuItem key={employee.id} value={employee.employeeCode}>
                      {employee.employeeCode} — {employee.fullName}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>

              <Button
                variant="outlined"
                startIcon={<RefreshIcon />}
                onClick={() => void eventsQuery.refetch()}
                disabled={eventsQuery.isFetching}
              >
                Refresh
              </Button>
            </Stack>
          </Stack>

          {eventsQuery.isLoading ? (
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
              <CircularProgress size={20} />
              <span>Loading attendance events…</span>
            </Stack>
          ) : eventsQuery.error ? (
            <Alert severity="error">{formatApiError(eventsQuery.error)}</Alert>
          ) : events.length === 0 ? (
            <Alert severity="info">No attendance events recorded yet.</Alert>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Occurred At</TableCell>
                    <TableCell>Employee</TableCell>
                    <TableCell>Factory</TableCell>
                    <TableCell>Gate</TableCell>
                    <TableCell>Direction</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Transaction ID</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {events.map((item) => (
                    <TableRow key={item.id} hover>
                      <TableCell>{formatTimestamp(item.occurredAt)}</TableCell>
                      <TableCell>
                        <strong>{item.employeeCode ?? item.employeeId}</strong>
                        {item.employeeName ? ` — ${item.employeeName}` : ''}
                      </TableCell>
                      <TableCell>{item.factoryCode ?? '—'}</TableCell>
                      <TableCell>
                        {item.gateCode ?? item.gateId}
                        {item.gateName ? ` (${item.gateName})` : ''}
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={item.direction}
                          color={item.direction === 'IN' ? 'primary' : 'secondary'}
                        />
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          label={item.status}
                          color={item.status === 'GRANTED' ? 'success' : 'warning'}
                        />
                      </TableCell>
                      <TableCell sx={{ fontFamily: 'monospace', fontSize: '0.8rem' }}>
                        {item.transactionId}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </Stack>
      </CardContent>
    </Card>
  )
}
