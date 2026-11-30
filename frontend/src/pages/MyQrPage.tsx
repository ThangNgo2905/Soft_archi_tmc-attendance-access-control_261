import { Alert, CircularProgress, Stack } from '@mui/material'
import { useSearchParams } from 'react-router-dom'
import { PageHeader } from '../components/common/PageHeader'
import { DynamicQrCard } from '../features/attendance/DynamicQrCard'
import { formatApiError } from '../features/attendance/useAttendance'
import { useEmployees } from '../features/employees/useEmployees'

export function MyQrPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const employeesQuery = useEmployees()

  const employees = employeesQuery.data?.data ?? []
  const requestedCode = searchParams.get('employeeCode') ?? ''
  const selectedEmployeeCode =
    employees.some((employee) => employee.employeeCode === requestedCode)
      ? requestedCode
      : employees[0]?.employeeCode ?? ''

  const handleSelectEmployeeCode = (code: string) => {
    setSearchParams({ employeeCode: code })
  }

  return (
    <>
      <PageHeader
        title="My QR"
        subtitle="Employee HMAC-SHA256 dynamic QR token (auto-rotates every 30 seconds)"
      />
      <Stack spacing={2}>
        {employeesQuery.isLoading ? (
          <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
            <CircularProgress size={20} />
            <span>Loading employee directory…</span>
          </Stack>
        ) : employeesQuery.error ? (
          <Alert severity="error">{formatApiError(employeesQuery.error)}</Alert>
        ) : (
          <DynamicQrCard
            employees={employees}
            selectedEmployeeCode={selectedEmployeeCode}
            onSelectEmployeeCode={handleSelectEmployeeCode}
          />
        )}
      </Stack>
    </>
  )
}
