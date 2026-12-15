package model;

/** Immutable breakdown of one monthly salary. */
public class SalaryDetails {
    private final double basic, hra, da, ta, pf, tax;

    public SalaryDetails(double basic, double hra, double da, double ta, double pf, double tax) {
        this.basic = basic;
        this.hra = hra;
        this.da = da;
        this.ta = ta;
        this.pf = pf;
        this.tax = tax;
    }

    public double getGrossSalary() { return basic + hra + da + ta; }
    public double getNetSalary() { return getGrossSalary() - pf - tax; }
    public double getBasic() { return basic; }
    public double getHra() { return hra; }
    public double getDa() { return da; }
    public double getTa() { return ta; }
    public double getPf() { return pf; }
    public double getTax() { return tax; }

    public String toSlip(Employee employee) {
        StringBuilder slip = new StringBuilder("========== SALARY SLIP ==========\n");
        slip.append("Pay Month     : ").append(java.time.YearMonth.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.ENGLISH))).append('\n');
        slip.append("Employee ID   : ").append(employee.getEmployeeId()).append('\n');
        slip.append("Name          : ").append(employee.getName()).append('\n');
        slip.append("Department    : ").append(employee.getDepartment()).append('\n');
        slip.append("Designation   : ").append(employee.getDesignation()).append('\n');
        slip.append("Employee Type : ").append(employee.getType().getLabel()).append('\n');
        line(slip, "Basic Salary", basic);
        line(slip, "HRA", hra);
        line(slip, "DA", da);
        line(slip, "TA", ta);
        line(slip, "Gross Salary", getGrossSalary());
        line(slip, "PF Deduction", pf);
        line(slip, "Tax", tax);
        line(slip, "Net Salary", getNetSalary());
        slip.append(String.format("Annual net (12 months) : Rs. %.2f%n", getNetSalary() * 12));
        return slip.append("=================================\n").toString();
    }

    private static void line(StringBuilder slip, String label, double amount) {
        slip.append(String.format("%-14s: Rs. %.2f%n", label, amount));
    }
}
