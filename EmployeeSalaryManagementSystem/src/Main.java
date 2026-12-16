import concurrency.AutoBackupTask;
import concurrency.PayrollProcessor;
import concurrency.PayslipGenerator;
import exception.DataAccessException;
import exception.DuplicateEmployeeException;
import exception.EmployeeNotFoundException;
import exception.InvalidEmployeeDataException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Properties;
import java.util.Scanner;
import model.Employee;
import model.EmployeeType;
import repository.CsvEmployeeRepository;
import repository.EmployeeRepository;
import repository.JdbcEmployeeRepository;
import service.EmployeeManager;
import service.ReportService;
import util.InputHelper;

/** Console menu. Run from the project root so that relative paths resolve.  ........*/
public class Main {
    private static final InputHelper input = new InputHelper(new Scanner(System.in));
    private static EmployeeManager manager;

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("   EMPLOYEE SALARY MANAGEMENT SYSTEM");
        System.out.println("========================================");
        try {
            EmployeeRepository repository = openRepository();
            manager = new EmployeeManager(repository);
            System.out.println("Storage: " + repository.describe());
            System.out.println("Records loaded: " + manager.snapshot().size());
        } catch (DataAccessException e) {
            System.out.println("Startup failed: " + e.getMessage());
            return;
        }

        Thread backup = new Thread(new AutoBackupTask(manager, new File("data/autosave.csv"), 30_000),
                "auto-backup");
        backup.setDaemon(true);
        backup.setPriority(Thread.MIN_PRIORITY);
        backup.start();

        try {
            runMenu();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Exiting.");
        } finally {
            backup.interrupt();
            try {
                backup.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Uses CSV unless config/db.properties selects JDBC. */
    static EmployeeRepository openRepository() {
        Properties config = new Properties();
        File file = new File("config/db.properties");
        if (file.exists()) {
            try (InputStream in = new FileInputStream(file)) {
                config.load(in);
            } catch (IOException e) {
                throw new DataAccessException("Could not read " + file, e);
            }
        }
        if ("jdbc".equalsIgnoreCase(config.getProperty("storage", "csv").trim())) {
            return new JdbcEmployeeRepository(config.getProperty("jdbc.url", "").trim(),
                    config.getProperty("jdbc.user", "").trim(), config.getProperty("jdbc.password", ""));
        }
        return new CsvEmployeeRepository(new File("data/employees.csv"));
    }

    private static void runMenu() {
        while (true) {
            System.out.println("\n--------------------------- MAIN MENU ---------------------------");
            System.out.println("RECORDS                          PAYROLL");
            System.out.println(" 1. Add employee                  8. Salary slip");
            System.out.println(" 2. View all employees            9. Total payroll (multithreaded)");
            System.out.println(" 3. Search by ID                 10. Generate all payslip files");
            System.out.println(" 4. Search (name/dept/type)      11. Increment one department");
            System.out.println(" 5. Update employee              12. Increment one employee");
            System.out.println(" 6. Delete employee");
            System.out.println(" 7. Undo last change");
            System.out.println("REPORTS");
            System.out.println("13. Sorted list                  16. Filter by net salary");
            System.out.println("14. Department summary           17. Department x type matrix");
            System.out.println("15. Top earners                  18. Statistics");
            System.out.println("                                  0. Exit");
            int choice = input.readInt("Enter your choice: ");
            if (choice == 0) {
                System.out.println("Thank you for using the system.");
                return;
            }
            try {
                handle(choice);
            } catch (EmployeeNotFoundException | DuplicateEmployeeException
                    | InvalidEmployeeDataException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (DataAccessException e) {
                System.out.println("Storage error: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("The operation was interrupted.");
                return;
            }
        }
    }

    private static void handle(int choice) throws EmployeeNotFoundException,
            DuplicateEmployeeException, InvalidEmployeeDataException, InterruptedException {
        List<Employee> all = manager.snapshot();
        switch (choice) {
            case 1: addEmployee(); break;
            case 2:
                show(all);
                if (!all.isEmpty()) {
                    System.out.printf("%d employee(s), total net Rs. %.2f%n", all.size(), ReportService.totalNet(all));
                }
                break;
            case 3: show(Collections.singletonList(manager.find(input.readInt("Employee ID: ")))); break;
            case 4: show(ReportService.search(all, input.readText("Search text: "))); break;
            case 5: updateEmployee(); break;
            case 6: deleteEmployee(); break;
            case 7: System.out.println(manager.undo() ? "Last change undone." : "Nothing to undo."); break;
            case 8: {
                Employee e = manager.find(input.readInt("Employee ID: "));
                String slip = e.calculateSalary().toSlip(e);
                System.out.print("\n" + slip);
                if (input.readLine("Save this slip to a file? (y/n): ").equalsIgnoreCase("y")) saveSlip(e, slip);
                break;
            }
            case 9: totalPayroll(all); break;
            case 10: {
                int count = new PayslipGenerator(new File("payslips")).generate(all);
                System.out.println(count + " payslip file(s) written to the payslips folder.");
                break;
            }
            case 11: incrementDepartment(all); break;
            case 12: {
                Employee e = manager.find(input.readInt("Employee ID: "));
                confirmIncrements(Collections.singletonMap(e.getEmployeeId(),
                        input.readDouble("Increment percent (-50 to 100): ")));
                break;
            }
            case 13: sortedList(all); break;
            case 14:
                if (all.isEmpty()) System.out.println("No employee records found.");
                ReportService.departmentTotals(all).forEach((department, total) -> {
                    List<Employee> staff = ReportService.filter(all, e -> e.getDepartment().equals(department));
                    System.out.printf("%-22s %3d staff  total Rs. %12.2f  average Rs. %11.2f  top: %s%n",
                            department, staff.size(), total, total / staff.size(),
                            ReportService.topEarners(staff, 1).get(0).getName());
                });
                break;
            case 15: {
                int count = input.readInt("How many? ");
                if (count <= 0) System.out.println("Enter a number above zero.");
                else show(ReportService.topEarners(all, count));
                break;
            }
            case 16: {
                double low = input.readDouble("Minimum net salary: ");
                double high = input.readDouble("Maximum net salary: ");
                if (low > high) System.out.println("Minimum cannot exceed maximum.");
                else show(ReportService.filter(all, e -> e.getNetSalary() >= low && e.getNetSalary() <= high));
                break;
            }
            case 17: System.out.print(ReportService.matrix(all)); break;
            case 18: System.out.print(ReportService.statistics(all)); break;
            default: System.out.println("Invalid choice. Please select from the menu.");
        }
    }

    private static List<Employee> all() { return manager.snapshot(); }

    private static void saveSlip(Employee e, String slip) {
        File file = new File("payslips/payslip_" + e.getEmployeeId() + ".txt");
        try {
            java.nio.file.Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
            java.nio.file.Files.write(file.toPath(), slip.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new DataAccessException("Could not write " + file, ex);
        }
        System.out.println("Saved to " + file.getPath());
    }

    private static void show(List<Employee> list) {
        System.out.print("\n" + ReportService.table(list));
    }

    private static void addEmployee()
            throws DuplicateEmployeeException, InvalidEmployeeDataException {
        System.out.println("1. Permanent  2. Contract  3. Intern");
        int type = input.readInt("Employee type: ");
        if (type < 1 || type > EmployeeType.values().length) {
            throw new InvalidEmployeeDataException("Invalid employee type.");
        }
        int next = all().stream().mapToInt(Employee::getEmployeeId).max().orElse(100) + 1;
        String typed = input.readLine("Employee ID [" + next + "]: ");
        int id;
        try {
            id = typed.isEmpty() ? next : Integer.parseInt(typed);
        } catch (NumberFormatException e) {
            throw new InvalidEmployeeDataException("Employee ID must be a whole number.");
        }
        if (manager.exists(id)) throw new DuplicateEmployeeException("Employee ID " + id + " already exists.");
        manager.add(EmployeeType.values()[type - 1].create(id,
                input.readText("Name: "),
                manager.canonicalDepartment(input.readText("Department: ")),
                input.readText("Designation: "),
                input.readDouble(type == 3 ? "Monthly stipend (Rs.): " : "Basic salary (Rs.): ")));
        System.out.println("Employee added successfully.");
    }

    private static void updateEmployee()
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        Employee old = manager.find(input.readInt("Employee ID to update: "));
        System.out.println("Press Enter to keep the current value.");
        String name = keep("Name", old.getName());
        String department = manager.canonicalDepartment(keep("Department", old.getDepartment()));
        String designation = keep("Designation", old.getDesignation());
        String salary = input.readLine("Basic salary [" + old.getBasicSalary() + "]: ");
        double basic;
        try {
            basic = salary.isEmpty() ? old.getBasicSalary() : Double.parseDouble(salary);
        } catch (NumberFormatException e) {
            throw new InvalidEmployeeDataException("Salary must be a number. Nothing was changed.");
        }
        Employee updated = old.getType().create(old.getEmployeeId(), name, department, designation, basic);
        manager.update(updated);
        System.out.printf("Net salary: Rs. %.2f -> Rs. %.2f%n", old.getNetSalary(), updated.getNetSalary());
        System.out.println("Employee updated successfully.");
    }

    private static String keep(String label, String current) {
        String value = input.readLine(label + " [" + current + "]: ");
        return value.isEmpty() ? current : value;
    }

    private static void deleteEmployee() throws EmployeeNotFoundException {
        Employee e = manager.find(input.readInt("Employee ID to delete: "));
        if (input.readLine("Delete " + e.getName() + "? (y/n): ").equalsIgnoreCase("y")) {
            manager.delete(e.getEmployeeId());
            System.out.println("Employee deleted. Use option 7 to undo.");
        } else {
            System.out.println("Delete cancelled.");
        }
    }

    private static void totalPayroll(List<Employee> all) throws InterruptedException {
        if (all.isEmpty()) {
            System.out.println("No employees available for payroll.");
            return;
        }
        StringBuilder trace = new StringBuilder();
        double total = new PayrollProcessor(all).process(Math.min(4, all.size()), trace);
        System.out.print(trace);
        System.out.printf("Total company net payroll: Rs. %.2f%n", total);
    }

    private static void incrementDepartment(List<Employee> all)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        String department = input.readText("Department: ");
        double percent = input.readDouble("Increment percent (-50 to 100): ");
        Map<Integer, Double> changes = new LinkedHashMap<>();
        for (Employee e : all) {
            if (e.getDepartment().equalsIgnoreCase(department)) changes.put(e.getEmployeeId(), percent);
        }
        confirmIncrements(changes);
    }

    /** Shows old and new salaries, and saves only after the user agrees. */
    private static void confirmIncrements(Map<Integer, Double> changes)
            throws EmployeeNotFoundException, InvalidEmployeeDataException {
        List<Employee> revised = manager.previewIncrements(changes);
        if (revised.isEmpty()) {
            System.out.println("No matching employees. Nothing was changed.");
            return;
        }
        for (Employee e : revised) {
            System.out.printf("%-7d %-20.20s Rs. %.2f -> Rs. %.2f%n", e.getEmployeeId(), e.getName(),
                    manager.find(e.getEmployeeId()).getBasicSalary(), e.getBasicSalary());
        }
        if (input.readLine("Apply these changes? (y/n): ").equalsIgnoreCase("y")) {
            System.out.println(manager.applyIncrements(changes) + " salary(ies) updated.");
        } else {
            System.out.println("Increment cancelled.");
        }
    }

    private static void sortedList(List<Employee> all) {
        System.out.println("1. ID  2. Name  3. Net (low to high)  4. Net (high to low)  5. Department");
        Comparator<Employee> order;
        switch (input.readInt("Sort by: ")) {
            case 1: order = Comparator.naturalOrder(); break;
            case 2: order = ReportService.BY_NAME; break;
            case 3: order = ReportService.BY_NET; break;
            case 4: order = ReportService.BY_NET.reversed(); break;
            case 5: order = ReportService.BY_DEPARTMENT; break;
            default: System.out.println("Invalid sort option."); return;
        }
        show(ReportService.sorted(all, order));
    }


}
