import { PageHeader } from '../components/common/PageHeader'
import { EmployeeTable } from '../features/employees/EmployeeTable'
import { useEmployees } from '../features/employees/useEmployees'

export function EmployeesPage() {
  const employeesQuery = useEmployees()

  return (
    <>
      <PageHeader
        title="Employees"
        subtitle="Employee identity directory across Binh Duong & Long An"
      />
      <EmployeeTable
        employees={employeesQuery.data?.data ?? []}
        isLoading={employeesQuery.isLoading}
        error={employeesQuery.error}
      />
    </>
  )
}
