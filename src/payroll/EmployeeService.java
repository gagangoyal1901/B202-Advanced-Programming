package payroll;

import java.io.IOException;
import java.util.*;

public final class EmployeeService {
    private final EmployeeFileRepository repository;
    private List<Employee> employees;

    public EmployeeService(EmployeeFileRepository repository) throws IOException {
        this.repository = repository;
        this.employees = new ArrayList<>(repository.load());
    }

    public List<Employee> getAll() { return List.copyOf(employees); }

    public List<Employee> search(String query) {
        String text = query.strip().toLowerCase(Locale.ROOT);
        return employees.stream().filter(employee -> employee.getId().toLowerCase(Locale.ROOT).contains(text)
                || employee.getName().toLowerCase(Locale.ROOT).contains(text)).toList();
    }

    private int indexOf(String id) {
        for (int i = 0; i < employees.size(); i++) {
            if (employees.get(i).getId().equalsIgnoreCase(id)) return i;
        }
        return -1;
    }

    public void add(Employee employee) throws IOException {
        if (indexOf(employee.getId()) >= 0) throw new IllegalArgumentException("Employee ID already exists.");
        List<Employee> updated = new ArrayList<>(employees);
        updated.add(employee);
        commit(updated);
    }

    public void update(String originalId, Employee employee) throws IOException {
        int index = indexOf(originalId);
        if (index < 0) throw new IllegalArgumentException("Employee not found.");
        int duplicate = indexOf(employee.getId());
        if (duplicate >= 0 && duplicate != index) throw new IllegalArgumentException("Employee ID already exists.");
        List<Employee> updated = new ArrayList<>(employees);
        updated.set(index, employee);
        commit(updated);
    }

    public void delete(String id) throws IOException {
        int index = indexOf(id);
        if (index < 0) throw new IllegalArgumentException("Employee not found.");
        List<Employee> updated = new ArrayList<>(employees);
        updated.remove(index);
        commit(updated);
    }

    private void commit(List<Employee> updated) throws IOException {
        repository.save(updated);
        employees = updated;
    }
}