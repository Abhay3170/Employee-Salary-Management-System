package repository;

import java.util.List;
import model.Employee;

/** Persistence abstraction: the service layer does not know whether data is in CSV or a database. */
public interface EmployeeRepository {
    List<Employee> loadAll();
    void add(Employee employee);
    void update(Employee employee);
    void delete(int employeeId);
    String describe();
}
