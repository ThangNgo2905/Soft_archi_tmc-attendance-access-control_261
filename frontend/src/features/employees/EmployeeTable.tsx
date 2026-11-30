import QrCode2Icon from '@mui/icons-material/QrCode2'
import {
  Alert,
  Button,
  Chip,
  CircularProgress,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
} from '@mui/material'
import { Link as RouterLink } from 'react-router-dom'
import type { Employee } from '../../api/employees'

type Props = {
  employees: Employee[]
  isLoading: boolean
  error: Error | null
}

export function EmployeeTable({ employees, isLoading, error }: Props) {
  if (isLoading) {
    return (
      <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
        <CircularProgress size={20} />
        <span>Loading employees…</span>
      </Stack>
    )
  }

  if (error) {
    return <Alert severity="error">Failed to load employees: {error.message}</Alert>
  }

  if (employees.length === 0) {
    return <Alert severity="info">No employees found.</Alert>
  }

  return (
    <TableContainer component={Paper} variant="outlined">
      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>Employee Code</TableCell>
            <TableCell>Full Name</TableCell>
            <TableCell>Factory</TableCell>
            <TableCell>Status</TableCell>
            <TableCell align="right">Dynamic QR</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {employees.map((employee) => (
            <TableRow key={employee.id} hover>
              <TableCell sx={{ fontFamily: 'monospace', fontWeight: 600 }}>
                {employee.employeeCode}
              </TableCell>
              <TableCell>{employee.fullName}</TableCell>
              <TableCell>{employee.factoryCode}</TableCell>
              <TableCell>
                <Chip
                  size="small"
                  label={employee.active ? 'Active' : 'Inactive'}
                  color={employee.active ? 'success' : 'default'}
                />
              </TableCell>
              <TableCell align="right">
                <Button
                  size="small"
                  variant="outlined"
                  startIcon={<QrCode2Icon />}
                  component={RouterLink}
                  to={`/my-qr?employeeCode=${encodeURIComponent(employee.employeeCode)}`}
                  disabled={!employee.active}
                >
                  View QR
                </Button>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}
