package concurrency;

import exception.DataAccessException;
import java.io.File;
import service.EmployeeManager;
import util.CsvUtil;

/** Daemon task: periodically saves a safety copy if records have changed. */
public class AutoBackupTask implements Runnable {
    private final EmployeeManager manager;
    private final File target;
    private final long intervalMillis;

    public AutoBackupTask(EmployeeManager manager, File target, long intervalMillis) {
        this.manager = manager;
        this.target = target;
        this.intervalMillis = intervalMillis;
    }

    @Override
    public void run() {
        int savedVersion = manager.getVersion();
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(intervalMillis);
                int current = manager.getVersion();
                if (current != savedVersion) {
                    try {
                        CsvUtil.write(target, manager.snapshot());
                        savedVersion = current;
                    } catch (DataAccessException e) {
                        System.out.println("\nAuto-backup failed: " + e.getMessage());
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // normal shutdown
        }
    }
}
