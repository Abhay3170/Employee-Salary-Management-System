package model;

import exception.InvalidEmployeeDataException;

/** HRA 10%, DA 5%, TA 1000, no PF, tax 2% of gross above 50000. */
public class ContractEmployee extends Employee {
    public ContractEmployee(int id, String name, String department, String designation, double basicSalary)
            throws InvalidEmployeeDataException {
        super(id, name, department, designation, basicSalary);
    }

    @Override
    public SalaryDetails calculateSalary() {
        double basic = getBasicSalary();
        double hra = basic * 0.10;
        double da = basic * 0.05;
        double ta = 1000;
        double gross = basic + hra + da + ta;
        double pf = 0;
        double tax = gross > 50000 ? gross * 0.02 : 0;
        return new SalaryDetails(basic, hra, da, ta, pf, tax);
    }

    @Override
    public EmployeeType getType() { return EmployeeType.CONTRACT; }
}
