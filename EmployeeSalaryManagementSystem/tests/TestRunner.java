import concurrency.AutoBackupTask;
import concurrency.PayrollProcessor;
import concurrency.PayslipGenerator;
import exception.DuplicateEmployeeException;
import exception.EmployeeNotFoundException;
import exception.InvalidEmployeeDataException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import model.Employee;
import model.EmployeeType;
import repository.CsvEmployeeRepository;
import service.EmployeeManager;
import service.ReportService;
import util.CsvUtil;
import util.FileUtil;

/** Self-checking test cases that need no external library. */
public class TestRunner {
    private static int passed, failed;

    private interface Action { void run() throws Exception; }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static void expect(String name, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            check(name, false);
        } catch (Exception e) {
            check(name, type.isInstance(e));
        }
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.01; }

    private static Employee make(EmployeeType type, int id, double basic) throws InvalidEmployeeDataException {
        return type.create(id, "Test Person", "IT", "Developer", basic);
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("esms-test").toFile();
        File data = new File(dir, "employees.csv");

        // Salary rules, including the tax boundary
        check("Permanent net, taxed", near(make(EmployeeType.PERMANENT, 1, 50000).getNetSalary(), 57650));
        check("Permanent net, untaxed", near(make(EmployeeType.PERMANENT, 1, 30000).getNetSalary(), 37400));
        check("Contract net, taxed", near(make(EmployeeType.CONTRACT, 1, 60000).getNetSalary(), 68600));
        check("No tax just below gross 50000",
                make(EmployeeType.PERMANENT, 1, 36923).calculateSalary().getTax() == 0);
        check("Tax applies just above gross 50000",
                make(EmployeeType.PERMANENT, 1, 36924).calculateSalary().getTax() > 0);
        check("Intern net is stipend + 500", near(make(EmployeeType.INTERN, 1, 15000).getNetSalary(), 15500));

        // Validation
        expect("Rejects ID 0", InvalidEmployeeDataException.class, () -> make(EmployeeType.INTERN, 0, 100));
        expect("Rejects negative salary", InvalidEmployeeDataException.class, () -> make(EmployeeType.INTERN, 1, -5));
        expect("Rejects NaN salary", InvalidEmployeeDataException.class, () -> make(EmployeeType.INTERN, 1, Double.NaN));
        expect("Rejects comma in name", InvalidEmployeeDataException.class,
                () -> EmployeeType.INTERN.create(1, "A,B", "IT", "Dev", 100));

        // Records, undo and persistence
        EmployeeManager manager = new EmployeeManager(new CsvEmployeeRepository(data));
        manager.add(make(EmployeeType.PERMANENT, 1, 40000));
        manager.add(make(EmployeeType.CONTRACT, 2, 60000));
        expect("Rejects duplicate ID", DuplicateEmployeeException.class,
                () -> manager.add(make(EmployeeType.INTERN, 1, 100)));
        expect("Reports missing ID", EmployeeNotFoundException.class, () -> manager.find(99));
        check("Records survive reload",
                new EmployeeManager(new CsvEmployeeRepository(data)).snapshot().size() == 2);
        manager.delete(1);
        manager.undo();
        check("Undo restores deleted record", manager.exists(1));
        java.util.Map<Integer, Double> raise = new java.util.LinkedHashMap<>();
        raise.put(1, 10.0);
        raise.put(99, 10.0);
        expect("Bulk increment with bad ID fails", EmployeeNotFoundException.class,
                () -> manager.applyIncrements(raise));
        check("...and changes nothing", manager.find(1).getBasicSalary() == 40000);
        raise.remove(99);
        manager.applyIncrements(raise);
        check("Increment of 10 percent applied", near(manager.find(1).getBasicSalary(), 44000));
        check("Department spelling reused", manager.canonicalDepartment("  it ").equals("IT"));

        // Files
        File bad = new File(dir, "bad.csv");
        try (Writer w = new FileWriter(bad)) {
            w.write(CsvUtil.HEADER + "\n5,INTERN,Good Name,HR,Trainee,9000\n6,BOSS,X Y,HR,Z,1\nbroken\n");
        }
        CsvUtil.ReadResult read = CsvUtil.read(bad);
        check("CSV keeps good rows and reports bad ones", read.employees.size() == 1 && read.errors.size() == 2);

        // Threads
        List<Employee> many = new ArrayList<>();
        for (int i = 1; i <= 2000; i++) many.add(make(EmployeeType.INTERN, i, 1000));
        check("Multithreaded total is exact", near(new PayrollProcessor(many).process(4, null), 3_000_000));
        check("Producer-consumer writes every slip",
                new PayslipGenerator(new File(dir, "slips")).generate(many.subList(0, 50)) == 50);

        // Daemon auto-backup: saves after a change and stops on interrupt
        File auto = new File(dir, "autosave.csv");
        Thread backup = new Thread(new AutoBackupTask(manager, auto, 20));
        backup.setDaemon(true);
        backup.start();
        Thread.sleep(100);
        manager.add(make(EmployeeType.INTERN, 3, 9000));
        Thread.sleep(300);
        backup.interrupt();
        backup.join(1000);
        check("Auto-backup writes changed records", auto.exists() && CsvUtil.read(auto).employees.size() == 3);
        check("Auto-backup stops when interrupted", !backup.isAlive());
        manager.delete(3);

        // Reports
        List<Employee> all = manager.snapshot();
        check("Top earner is highest paid", ReportService.topEarners(all, 1).get(0).getEmployeeId() == 2);
        check("Search ignores case", ReportService.search(all, "DEVEL").size() == 2);
        check("Department total matches overall total",
                near(ReportService.departmentTotals(all).get("IT"), ReportService.totalNet(all)));

        // Preview, rollback, register and byte order mark
        double before = manager.find(1).getBasicSalary();
        manager.previewIncrements(raise);
        check("Preview changes nothing", manager.find(1).getBasicSalary() == before);
        check("Search matches department", ReportService.search(all, all.get(0).getDepartment()).size() > 0);
        try (Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(bad), "UTF-8")) {
            w.write("\uFEFF" + CsvUtil.HEADER + "\n");
        }
        check("Accepts CSV with byte order mark", CsvUtil.read(bad).errors.isEmpty());
        CsvEmployeeRepository real = new CsvEmployeeRepository(new File(dir, "flaky.csv"));
        int[] updates = {0};
        EmployeeManager flaky = new EmployeeManager(new repository.EmployeeRepository() {
            public List<Employee> loadAll() { return real.loadAll(); }
            public void add(Employee e) { real.add(e); }
            public void update(Employee e) {
                if (++updates[0] == 2) throw new exception.DataAccessException("disk full");
                real.update(e);
            }
            public void delete(int id) { real.delete(id); }
            public String describe() { return "test"; }
        });
        flaky.add(make(EmployeeType.INTERN, 1, 1000));
        flaky.add(make(EmployeeType.INTERN, 2, 1000));
        java.util.Map<Integer, Double> both = new java.util.LinkedHashMap<>();
        both.put(1, 10.0);
        both.put(2, 10.0);
        expect("Failed save is reported", exception.DataAccessException.class, () -> flaky.applyIncrements(both));
        check("...and earlier saves are rolled back", flaky.find(1).getBasicSalary() == 1000);

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
