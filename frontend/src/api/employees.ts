import { apiGet } from './client'

export type Employee = {
  id: string
  employeeCode: string
  fullName: string
  factoryCode: string
  active: boolean
}

export function fetchEmployees() {
  return apiGet<Employee[]>('/api/v1/employees')
}
