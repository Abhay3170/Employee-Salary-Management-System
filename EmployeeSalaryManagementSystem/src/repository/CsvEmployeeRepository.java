package repository;

import exception.DataAccessException;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Employee;
import util.CsvUtil;

/** Stores all records in one CSV file. */
public class CsvEmployeeRepository implements EmployeeRepository {
    private final File file;
    private Map<Integer, Employee> records = new LinkedHashMap<>();

    public CsvEmployeeRepository(File file) { this.file = file; }

    @Override
    public List<Employee> loadAll() {
        records.clear();
        if (file.exists()) {
            CsvUtil.ReadResult result = CsvUtil.read(file);
            // Refuse to continue: the next save would silently drop the bad lines.
            if (!result.errors.isEmpty()) {
                throw new DataAccessException("Data file " + file + " is damaged. " + result.errors.get(0));
            }
            for (Employee e : result.employees) {
                if (records.put(e.getEmployeeId(), e) != null) {
                    throw new DataAccessException("Duplicate ID " + e.getEmployeeId() + " in " + file);
                }
            }
        }
        return new ArrayList<>(records.values());
    }

    @Override
    public void add(Employee employee) { update(employee); }

    @Override
    public void update(Employee employee) {
        Map<Integer, Employee> copy = new LinkedHashMap<>(records);
        copy.put(employee.getEmployeeId(), employee);
        save(copy);
    }

    @Override
    public void delete(int employeeId) {
        Map<Integer, Employee> copy = new LinkedHashMap<>(records);
        copy.remove(employeeId);
        save(copy);
    }

    /** Memory changes only after the file has been written successfully. */
    private void save(Map<Integer, Employee> updated) {
        CsvUtil.write(file, updated.values());
        records = updated;
    }

    @Override
    public String describe() { return "CSV file " + file.getPath(); }
}
