package service;

import exception.DataAccessException;
import exception.DuplicateEmployeeException;
import exception.EmployeeNotFoundException;
import exception.InvalidEmployeeDataException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Employee;
import repository.EmployeeRepository;

/**
 * Business rules for employee records. Public methods that touch shared state are
 * synchronized because the auto-backup thread reads while the menu thread writes.
 * The repository is always updated before memory.
 */
public class EmployeeManager {
    private static final int UNDO_LIMIT = 20;

    /** One record change. before == null means added; after == null means deleted. */
    private static class Change {
        final Employee before, after;

        Change(Employee before, Employee after) {
            this.before = before;
            this.after = after;
        }
    }

    private final EmployeeRepository repository;
    private final Map<Integer, Employee> employees = new LinkedHashMap<>();
    private final Deque<List<Change>> undoStack = new ArrayDeque<>();
    private final List<String> activity = new ArrayList<>();
    private int version;
    private java.util.function.Consumer<String> auditor = message -> { };

    public synchronized void setAuditor(java.util.function.Consumer<String> auditor) { this.auditor = auditor; }

    public EmployeeManager(EmployeeRepository repository) {
        this.repository = repository;
        for (Employee e : repository.loadAll()) employees.put(e.getEmployeeId(), e);
    }

    public synchronized void add(Employee employee) throws DuplicateEmployeeException {
        if (employees.containsKey(employee.getEmployeeId())) {
            throw new DuplicateEmployeeException("Employee ID " + employee.getEmployeeId() + " already exists.");
        }
        apply(new Change(null, employee));
        remember(new Change(null, employee));
        record("Added employee " + employee.getEmployeeId());
    }

    public synchronized Employee find(int id) throws EmployeeNotFoundException {
        Employee employee = employees.get(id);
        if (employee == null) throw new EmployeeNotFoundException("No employee with ID " + id + ".");
        return employee;
    }

    public synchronized void update(Employee updated) throws EmployeeNotFoundException {
        Change change = new Change(find(updated.getEmployeeId()), updated);
        apply(change);
        remember(change);
        record("Updated employee " + updated.getEmployeeId());
    }

    public synchronized void delete(int id) throws EmployeeNotFoundException {
        Change change = new Change(find(id), null);
        apply(change);
        remember(change);
        record("Deleted employee " + id);
    }

    /** Validates every entry and returns the revised records without saving anything. */
    public synchronized List<Employee> previewIncrements(Map<Integer, Double> percentById)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        List<Employee> revised = new ArrayList<>();
        for (Map.Entry<Integer, Double> entry : percentById.entrySet()) {
            Employee old = find(entry.getKey());
            double percent = entry.getValue();
            if (!(percent >= -50 && percent <= 100)) {
                throw new InvalidEmployeeDataException("Increment must be between -50 and 100 percent.");
            }
            revised.add(old.getType().create(old.getEmployeeId(), old.getName(),
                    old.getDepartment(), old.getDesignation(),
                    old.getBasicSalary() * (1 + percent / 100)));
        }
        return revised;
    }

    public synchronized int applyIncrements(Map<Integer, Double> percentById)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        List<Change> batch = new ArrayList<>();
        for (Employee revised : previewIncrements(percentById)) {
            batch.add(new Change(find(revised.getEmployeeId()), revised));
        }
        if (batch.isEmpty()) return 0;
        applyAll(batch);
        push(batch);
        record("Salary increment applied to " + batch.size() + " employee(s)");
        return batch.size();
    }

    public synchronized boolean undo() {
        List<Change> batch = undoStack.peek();
        if (batch == null) return false;
        List<Change> reverse = new ArrayList<>();
        for (Change change : batch) reverse.add(new Change(change.after, change.before));
        applyAll(reverse);
        undoStack.pop();
        record("Undid last change");
        return true;
    }

    /** All or nothing: if one save fails, the earlier ones are reverted. */
    private void applyAll(List<Change> batch) {
        int done = 0;
        try {
            for (Change change : batch) {
                apply(change);
                done++;
            }
        } catch (DataAccessException failure) {
            while (done > 0) {
                Change change = batch.get(--done);
                apply(new Change(change.after, change.before));
            }
            throw failure;
        }
    }

    /** Reuses the existing spelling, so "sales" and "Sales" are one department. */
    public synchronized String canonicalDepartment(String input) {
        String wanted = input.trim().replaceAll("\\s+", " ");
        return employees.values().stream()
                .map(Employee::getDepartment)
                .filter(name -> name.equalsIgnoreCase(wanted))
                .findFirst()
                .orElse(wanted);
    }

    /** A copy that callers may sort or iterate without affecting the records. */
    public synchronized List<Employee> snapshot() { return new ArrayList<>(employees.values()); }

    public synchronized boolean exists(int id) { return employees.containsKey(id); }

    public synchronized int getVersion() { return version; }

    public synchronized List<String> getActivity() { return new ArrayList<>(activity); }

    private void apply(Change change) {
        if (change.after == null) {
            int id = change.before.getEmployeeId();
            repository.delete(id);
            employees.remove(id);
        } else {
            if (change.before == null) repository.add(change.after);
            else repository.update(change.after);
            employees.put(change.after.getEmployeeId(), change.after);
        }
        version++;
    }

    private void remember(Change change) {
        List<Change> batch = new ArrayList<>();
        batch.add(change);
        push(batch);
    }

    private void push(List<Change> batch) {
        undoStack.push(batch);
        if (undoStack.size() > UNDO_LIMIT) undoStack.removeLast();
    }

    private void record(String message) {
        auditor.accept(message);
        activity.add(java.time.LocalDateTime.now().withNano(0) + "  " + message);
    }
}
