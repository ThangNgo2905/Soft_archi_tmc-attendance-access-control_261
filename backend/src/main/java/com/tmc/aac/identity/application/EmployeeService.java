package com.tmc.aac.identity.application;

import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.port.IEmployeeRepository;
import com.tmc.aac.shared.exception.NotImplementedException;
import com.tmc.aac.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class EmployeeService {

	private final IEmployeeRepository employeeRepository;

	public EmployeeService(IEmployeeRepository employeeRepository) {
		this.employeeRepository = employeeRepository;
	}

	public List<Employee> listEmployees() {
		return employeeRepository.findAll();
	}

	public Employee getEmployee(UUID id) {
		return employeeRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Employee", id));
	}

	public Employee createEmployee(Employee employee) {
		throw new NotImplementedException("create employee / QR issuance");
	}
}
