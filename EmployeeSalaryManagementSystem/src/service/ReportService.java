package service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import model.Employee;
import model.EmployeeType;

/** Read-only searches, sorting and reports over a list of employees. */
public final class ReportService {
    public static final Comparator<Employee> BY_NAME =
            Comparator.comparing(Employee::getName, String.CASE_INSENSITIVE_ORDER)
                      .thenComparing(Comparator.naturalOrder());
    public static final Comparator<Employee> BY_NET =
            Comparator.comparingDouble(Employee::getNetSalary).thenComparing(Comparator.naturalOrder());
    public static final Comparator<Employee> BY_DEPARTMENT =
            Comparator.comparing(Employee::getDepartment, String.CASE_INSENSITIVE_ORDER)
                      .thenComparing(BY_NET.reversed());

    private ReportService() { }

    public static List<Employee> filter(List<Employee> list, Predicate<Employee> condition) {
        return list.stream().filter(condition).collect(Collectors.toList());
    }

    /** Case-insensitive partial match on name, designation, department or type. */
    public static List<Employee> search(List<Employee> list, String keyword) {
        String key = keyword.toLowerCase();
        return filter(list, e -> e.getName().toLowerCase().contains(key)
                || e.getDesignation().toLowerCase().contains(key)
                || e.getDepartment().toLowerCase().contains(key)
                || e.getType().getLabel().toLowerCase().contains(key));
    }

    public static List<Employee> sorted(List<Employee> list, Comparator<Employee> order) {
        return list.stream().sorted(order).collect(Collectors.toList());
    }

    /** Bounded wildcard: accepts a collection of Employee or of any subclass. */
    public static double totalNet(Collection<? extends Employee> list) {
        return list.stream().mapToDouble(Employee::getNetSalary).sum();
    }

    /** Highest earners first, taken from a max-priority queue. */
    public static List<Employee> topEarners(List<Employee> list, int count) {
        PriorityQueue<Employee> queue = new PriorityQueue<>(Math.max(1, list.size()), BY_NET.reversed());
        queue.addAll(list);
        List<Employee> top = new ArrayList<>();
        while (top.size() < count && !queue.isEmpty()) top.add(queue.poll());
        return top;
    }

    public static Optional<Double> secondHighestNet(List<Employee> list) {
        return list.stream().map(Employee::getNetSalary).distinct()
                .sorted(Comparator.reverseOrder()).skip(1).limit(1).findFirst();
    }

    /** Net payroll per department, in alphabetical order. */
    public static Map<String, Double> departmentTotals(List<Employee> list) {
        return list.stream().collect(Collectors.groupingBy(Employee::getDepartment,
                TreeMap::new, Collectors.summingDouble(Employee::getNetSalary)));
    }

    public static String table(List<Employee> list) {
        if (list.isEmpty()) return "No matching employee records.\n";
        StringBuilder out = new StringBuilder(String.format("%-7s %-20s %-14s %-18s %12s %12s  %s%n",
                "ID", "Name", "Department", "Designation", "Basic (Rs.)", "Net (Rs.)", "Type"));
        out.append("--------------------------------------------------------------------------------------------\n");
        for (Iterator<Employee> it = list.iterator(); it.hasNext(); ) {
            Employee e = it.next();
            out.append(String.format("%-7d %-20.20s %-14.14s %-18.18s %12.2f %12.2f  %s%n",
                    e.getEmployeeId(), e.getName(), e.getDepartment(), e.getDesignation(),
                    e.getBasicSalary(), e.getNetSalary(), e.getType().getLabel()));
        }
        return out.toString();
    }

    /** Net salary by department (rows) and employee type (columns) in a 2D array. */
    public static String matrix(List<Employee> list) {
        if (list.isEmpty()) return "No employee records found.\n";
        List<String> departments = new ArrayList<>(
                list.stream().map(Employee::getDepartment).collect(Collectors.toCollection(TreeSet::new)));
        EmployeeType[] types = EmployeeType.values();
        double[][] totals = new double[departments.size()][types.length];
        for (Employee e : list) {
            totals[departments.indexOf(e.getDepartment())][e.getType().ordinal()] += e.getNetSalary();
        }
        StringBuilder out = new StringBuilder(String.format("%-16s", "Department"));
        for (EmployeeType type : types) out.append(String.format("%14s", type.getLabel()));
        out.append(String.format("%15s%n", "Total"));
        double[] columns = new double[types.length];
        double grand = 0;
        for (int row = 0; row < totals.length; row++) {
            out.append(String.format("%-16.16s", departments.get(row)));
            double rowTotal = 0;
            for (int col = 0; col < types.length; col++) {
                out.append(String.format("%14.2f", totals[row][col]));
                rowTotal += totals[row][col];
                columns[col] += totals[row][col];
            }
            grand += rowTotal;
            out.append(String.format("%15.2f%n", rowTotal));
        }
        out.append(String.format("%-16s", "Total"));
        for (double column : columns) out.append(String.format("%14.2f", column));
        return out.append(String.format("%15.2f%n", grand)).toString();
    }

    public static String statistics(List<Employee> list) {
        if (list.isEmpty()) return "No employee records found.\n";
        DoubleSummaryStatistics stats = list.stream().mapToDouble(Employee::getNetSalary).summaryStatistics();
        Set<String> designations = list.stream().map(Employee::getDesignation)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        StringBuilder out = new StringBuilder();
        out.append(String.format("Employees        : %d%n", stats.getCount()));
        out.append(String.format("Total net        : Rs. %.2f%n", stats.getSum()));
        out.append(String.format("Average net      : Rs. %.2f%n", stats.getAverage()));
        out.append(String.format("Highest / lowest : Rs. %.2f / Rs. %.2f%n", stats.getMax(), stats.getMin()));
        secondHighestNet(list).ifPresent(v -> out.append(String.format("Second highest   : Rs. %.2f%n", v)));
        Map<String, Long> byType = list.stream().collect(Collectors.groupingBy(
                e -> e.getType().getLabel(), TreeMap::new, Collectors.counting()));
        out.append("By type          : ").append(byType).append('\n');
        out.append("Designations     : ").append(String.join(", ", designations)).append('\n');
        return out.toString();
    }
}
