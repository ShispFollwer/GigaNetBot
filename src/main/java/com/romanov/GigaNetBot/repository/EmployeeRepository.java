package com.romanov.GigaNetBot.repository;

import com.romanov.GigaNetBot.models.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
}
