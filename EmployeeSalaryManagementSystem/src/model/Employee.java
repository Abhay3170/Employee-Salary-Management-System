package model;

import exception.InvalidEmployeeDataException;
import payroll.SalaryCalculable;

/**
 * Abstract, immutable employee record. An "update" creates a new object, so
 * background threads can read employees safely and undo can keep old versions.
 */
public abstract class Employee implements SalaryCalculable, Comparable<Employee> {
    public static final int MAX_ID = 999_999;
    public static final double MAX_SALARY = 10_000_000;

    private final int employeeId;
    private final String name;
    private final String department;
    private final String designation;
    private final double basicSalary;

    protected Employee(int employeeId, String name, String department, String designation,
                       double basicSalary) throws InvalidEmployeeDataException {
        if (employeeId <= 0 || employeeId > MAX_ID) {
            throw new InvalidEmployeeDataException("Employee ID must be between 1 and " + MAX_ID + ".");
        }
        // The negated form also rejects NaN.
        if (!(basicSalary >= 1 && basicSalary <= MAX_SALARY)) {
            throw new InvalidEmployeeDataException("Basic salary must be between 1 and 10000000.");
        }
        this.employeeId = employeeId;
        this.name = clean(name, "Name", "[A-Za-z][A-Za-z .'-]{1,39}");
        this.department = clean(department, "Department", "[A-Za-z0-9][A-Za-z0-9 .&/()-]{0,29}");
        this.designation = clean(designation, "Designation", "[A-Za-z0-9][A-Za-z0-9 .&/()-]{0,29}");
        this.basicSalary = Math.round(basicSalary * 100) / 100.0;
    }

    /** Trims, collapses repeated spaces and validates a text field. */
    private static String clean(String value, String field, String pattern)
            throws InvalidEmployeeDataException {
        String result = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (!result.matches(pattern)) {
            throw new InvalidEmployeeDataException(field + " is empty, too long or has invalid characters.");
        }
        return result;
    }

    public int getEmployeeId() { return employeeId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public String getDesignation() { return designation; }
    public double getBasicSalary() { return basicSalary; }
    public double getNetSalary() { return calculateSalary().getNetSalary(); }

    public abstract EmployeeType getType();

    /** Natural ordering is by employee ID. */
    @Override
    public int compareTo(Employee other) {
        return Integer.compare(employeeId, other.employeeId);
    }

    @Override
    public boolean equals(Object other) {
        return this == other
                || (other instanceof Employee && ((Employee) other).employeeId == employeeId);
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(employeeId);
    }
}
