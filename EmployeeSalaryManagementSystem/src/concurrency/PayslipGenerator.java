package concurrency;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import model.Employee;

/** One producer queues employees; two consumers write their payslip files. */
public class PayslipGenerator {
    private final File folder;

    public PayslipGenerator(File folder) { this.folder = folder; }

    /** @return the number of payslip files written */
    public int generate(List<Employee> employees) throws InterruptedException {
        folder.mkdirs();
        BoundedBuffer<Employee> buffer = new BoundedBuffer<>(5);
        AtomicInteger written = new AtomicInteger();
        Runnable consumer = () -> {
            try {
                Employee e;
                while ((e = buffer.take()) != null) {
                    File file = new File(folder, "payslip_" + e.getEmployeeId() + ".txt");
                    try (Writer writer = new FileWriter(file)) {
                        writer.write(e.calculateSalary().toSlip(e));
                        written.incrementAndGet();
                    } catch (IOException ex) {
                        System.out.println("Could not write " + file + ": " + ex.getMessage());
                    }
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        };
        Thread first = new Thread(consumer, "payslip-writer-1");
        Thread second = new Thread(consumer, "payslip-writer-2");
        first.start();
        second.start();
        try {
            for (Employee e : employees) buffer.put(e);
        } finally {
            buffer.close();
        }
        first.join();
        second.join();
        return written.get();
    }
}
