package model;

import exception.InvalidEmployeeDataException;

/** The supported employee categories, and a factory for the matching subclass. */
public enum EmployeeType {
    PERMANENT("Permanent"), CONTRACT("Contract"), INTERN("Intern");

    private final String label;

    EmployeeType(String label) { this.label = label; }

    public String getLabel() { return label; }

    public Employee create(int id, String name, String department, String designation,
                           double basicSalary) throws InvalidEmployeeDataException {
        switch (this) {
            case PERMANENT: return new PermanentEmployee(id, name, department, designation, basicSalary);
            case CONTRACT:  return new ContractEmployee(id, name, department, designation, basicSalary);
            default:        return new InternEmployee(id, name, department, designation, basicSalary);
        }
    }

    public static EmployeeType parse(String text) throws InvalidEmployeeDataException {
        for (EmployeeType type : values()) {
            if (type.name().equalsIgnoreCase(text.trim())) return type;
        }
        throw new InvalidEmployeeDataException("Unknown employee type: " + text);
    }
}
