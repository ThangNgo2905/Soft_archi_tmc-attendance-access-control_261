package com.tmc.aac.identity.port;

import com.tmc.aac.identity.domain.Employee;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IEmployeeRepository {

	List<Employee> findAll();

	Optional<Employee> findById(UUID id);

	Optional<Employee> findByEmployeeCode(String employeeCode);

	Employee save(Employee employee);
}
