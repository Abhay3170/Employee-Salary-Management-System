package model;

import exception.InvalidEmployeeDataException;

/** Basic is the stipend. TA 500 only, with no PF and no tax. */
public class InternEmployee extends Employee {
    public InternEmployee(int id, String name, String department, String designation, double basicSalary)
            throws InvalidEmployeeDataException {
        super(id, name, department, designation, basicSalary);
    }

    @Override
    public SalaryDetails calculateSalary() {
        double basic = getBasicSalary();
        double hra = 0;
        double da = 0;
        double ta = 500;
        double gross = basic + hra + da + ta;
        double pf = 0;
        double tax = 0;
        return new SalaryDetails(basic, hra, da, ta, pf, tax);
    }

    @Override
    public EmployeeType getType() { return EmployeeType.INTERN; }
}
