package concurrency;

import java.util.ArrayList;
import java.util.List;
import model.Employee;

/** Splits the payroll between several threads that add to one shared total. */
public class PayrollProcessor {
    private final List<Employee> employees;
    private double total;

    public PayrollProcessor(List<Employee> employees) { this.employees = employees; }

    /** Critical section: without synchronized, concurrent additions could be lost. */
    private synchronized void addToTotal(double amount) { total += amount; }

    /** @param trace receives thread states, or null for no tracing */
    public double process(int threadCount, StringBuilder trace) throws InterruptedException {
        total = 0;
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            final int first = i;
            workers.add(new Thread(() -> {
                for (int j = first; j < employees.size(); j += threadCount) {
                    addToTotal(employees.get(j).getNetSalary());
                }
            }, "payroll-worker-" + (i + 1)));
        }
        for (Thread worker : workers) {
            Thread.State before = worker.getState();
            worker.start();
            if (trace != null) trace.append(worker.getName()).append(": ").append(before);
            if (trace != null) trace.append(" -> started\n");
        }
        for (Thread worker : workers) {
            worker.join();
            if (trace != null) trace.append(worker.getName()).append(": ").append(worker.getState()).append('\n');
        }
        synchronized (this) {
            return total;
        }
    }
}
