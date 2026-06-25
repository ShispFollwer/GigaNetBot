package com.romanov.GigaNetBot.service;

import com.romanov.GigaNetBot.models.Employee;
import com.romanov.GigaNetBot.models.Trip;
import com.romanov.GigaNetBot.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EmployeeService {

    private static final Logger logger = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public Employee save(Employee employee) {
        return employeeRepository.save(employee);
    }

    @Transactional
    public boolean deleteEmployee(Long employeeId) {
        Optional<Employee> optional = employeeRepository.findById(employeeId);
        if (optional.isEmpty()) {
            return false;
        }

        Employee emp = optional.get();

        if (emp.getTrips() != null && !emp.getTrips().isEmpty()) {
            for (Trip trip : emp.getTrips()) {
                trip.getParticipants().remove(emp);
            }
        }

        employeeRepository.delete(emp);
        logger.info("✅ Сотрудник удалён: {} (id={})", emp.getName(), employeeId);
        return true;
    }

    @Transactional(readOnly = true)
    public List<Employee> findAll() {
        return employeeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Employee> findById(Long id) {
        return employeeRepository.findById(id);
    }
}