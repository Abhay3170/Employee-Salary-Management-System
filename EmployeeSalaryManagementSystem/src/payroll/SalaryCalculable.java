package payroll;

import model.SalaryDetails;

/** Contract for anything whose salary can be computed. */
public interface SalaryCalculable {
    SalaryDetails calculateSalary();
}
