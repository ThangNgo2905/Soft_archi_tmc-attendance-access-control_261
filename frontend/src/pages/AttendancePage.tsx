import { Alert, Stack } from '@mui/material'
import { PageHeader } from '../components/common/PageHeader'
import { AttendanceEventsTable } from '../features/attendance/AttendanceEventsTable'
import { AttendanceScanForm } from '../features/attendance/AttendanceScanForm'
import { formatApiError } from '../features/attendance/useAttendance'
import { useEmployees } from '../features/employees/useEmployees'
import { useGates } from '../features/gates/useGates'

export function AttendancePage() {
  const employeesQuery = useEmployees()
  const gatesQuery = useGates()

  const employees = employeesQuery.data?.data ?? []
  const gates = gatesQuery.data?.data ?? []

  return (
    <>
      <PageHeader
        title="Attendance"
        subtitle="Entry/exit events, gate scan testing, and live monitoring"
      />
      <Stack spacing={3}>
        {employeesQuery.error ? (
          <Alert severity="error">{formatApiError(employeesQuery.error)}</Alert>
        ) : null}
        {gatesQuery.error ? (
          <Alert severity="error">{formatApiError(gatesQuery.error)}</Alert>
        ) : null}
        <AttendanceScanForm employees={employees} gates={gates} />
        <AttendanceEventsTable employees={employees} />
      </Stack>
    </>
  )
}
