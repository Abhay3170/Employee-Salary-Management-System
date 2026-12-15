package util;

import exception.DataAccessException;
import exception.InvalidEmployeeDataException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import model.Employee;
import model.EmployeeType;

/** Reads and writes employee CSV files. Validation forbids commas inside fields. */
public final class CsvUtil {
    public static final String HEADER = "id,type,name,department,designation,basicSalary";

    /** Valid records plus a message for every rejected line. */
    public static class ReadResult {
        public final List<Employee> employees = new ArrayList<>();
        public final List<String> errors = new ArrayList<>();
    }

    private CsvUtil() { }

    public static ReadResult read(File file) {
        ReadResult result = new ReadResult();
        try (BufferedReader reader = new BufferedReader(new java.io.InputStreamReader(
                new java.io.FileInputStream(file), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                // Excel may start a UTF-8 file with a byte order mark.
                if (number == 1) line = line.replaceFirst("^(\uFEFF|\u00EF\u00BB\u00BF)", "");
                if (line.trim().isEmpty() || line.trim().equalsIgnoreCase(HEADER)) continue;
                try {
                    result.employees.add(parse(line));
                } catch (InvalidEmployeeDataException | NumberFormatException e) {
                    result.errors.add("Line " + number + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + file, e);
        }
        return result;
    }

    private static Employee parse(String line) throws InvalidEmployeeDataException {
        String[] part = line.split(",", -1);
        if (part.length != 6) throw new InvalidEmployeeDataException("Expected 6 columns.");
        return EmployeeType.parse(part[1]).create(Integer.parseInt(part[0].trim()),
                part[2], part[3], part[4], Double.parseDouble(part[5].trim()));
    }

    /** Writes to a temporary file first so a failure cannot destroy the old file. */
    public static void write(File file, Collection<? extends Employee> employees) {
        File parent = file.getAbsoluteFile().getParentFile();
        File temp = new File(parent, file.getName() + ".tmp");
        try {
            Files.createDirectories(parent.toPath());
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(temp))) {
                writer.write(HEADER);
                writer.newLine();
                for (Employee e : employees) {
                    writer.write(String.format(Locale.ROOT, "%d,%s,%s,%s,%s,%.2f", e.getEmployeeId(),
                            e.getType(), e.getName(), e.getDepartment(), e.getDesignation(),
                            e.getBasicSalary()));
                    writer.newLine();
                }
            }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new DataAccessException("Could not write " + file, e);
        }
    }
}
