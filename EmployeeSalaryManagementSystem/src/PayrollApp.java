import concurrency.AutoBackupTask;
import concurrency.PayslipGenerator;
import java.awt.*;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import model.Employee;
import model.EmployeeType;
import service.EmployeeManager;
import service.ReportService;

/** Desktop window for the same data and rules as the console menu. */
public class PayrollApp {
    private final EmployeeManager manager;
    private final JFrame frame = new JFrame("Employee Salary Management System");
    private final JTextField search = new JTextField(24);
    private final JLabel status = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Name", "Department", "Designation", "Type", "Basic (Rs.)", "Net (Rs.)"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
        @Override public Class<?> getColumnClass(int c) {
            return c == 0 ? Integer.class : c >= 5 ? Double.class : String.class;
        }
    };
    private final JTable table = new JTable(model);

    private interface Action { void run() throws Exception; }

    private PayrollApp(EmployeeManager manager) { this.manager = manager; }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                EmployeeManager manager = new EmployeeManager(Main.openRepository());
                Thread backup = new Thread(new AutoBackupTask(manager, new File("data/autosave.csv"), 30_000));
                backup.setDaemon(true);
                backup.start();
                new PayrollApp(manager).open();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Startup failed: " + e.getMessage());
            }
        });
    }

    private void open() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        button(buttons, "Add", () -> edit(null));
        button(buttons, "Edit", () -> edit(selected()));
        button(buttons, "Delete", this::delete);
        button(buttons, "Undo", () -> {
            if (!manager.undo()) message("Nothing to undo.");
        });
        button(buttons, "Salary slip", () -> {
            Employee e = selected();
            text("Salary slip", e.calculateSalary().toSlip(e));
        });
        button(buttons, "Raise employee", () -> raise(Collections.singletonList(selected())));
        button(buttons, "Raise department", () -> {
            String department = selected().getDepartment();
            raise(ReportService.filter(manager.snapshot(), e -> e.getDepartment().equalsIgnoreCase(department)));
        });
        button(buttons, "Reports", this::reports);
        button(buttons, "All payslips", () -> message(new PayslipGenerator(new File("payslips"))
                .generate(manager.snapshot()) + " payslip file(s) written to the payslips folder."));

        JPanel top = new JPanel(new BorderLayout());
        top.add(buttons, BorderLayout.NORTH);
        JPanel find = new JPanel(new FlowLayout(FlowLayout.LEFT));
        find.add(new JLabel("Search name, department, designation or type:"));
        find.add(search);
        top.add(find, BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });

        table.setAutoCreateRowSorter(true);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultTableCellRenderer money = new DefaultTableCellRenderer() {
            @Override protected void setValue(Object value) {
                setHorizontalAlignment(RIGHT);
                setText(value == null ? "" : String.format("%,.2f", (Double) value));
            }
        };
        table.setDefaultRenderer(Double.class, money);
        status.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        frame.add(top, BorderLayout.NORTH);
        frame.add(new JScrollPane(table));
        frame.add(status, BorderLayout.SOUTH);
        frame.setSize(950, 560);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        refresh();
        frame.setVisible(true);
    }

    /** Runs an action, shows any error in a dialog and reloads the table. */
    private void button(JPanel panel, String label, Action action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> {
            try {
                action.run();
            } catch (Exception e) {
                message(e.getMessage());
            }
            refresh();
        });
        panel.add(button);
    }

    private void refresh() {
        List<Employee> list = ReportService.search(manager.snapshot(), search.getText().trim());
        model.setRowCount(0);
        for (Employee e : list) {
            model.addRow(new Object[]{e.getEmployeeId(), e.getName(), e.getDepartment(), e.getDesignation(),
                    e.getType().getLabel(), e.getBasicSalary(), e.getNetSalary()});
        }
        status.setText(String.format("%d employee(s) shown | Total net salary: Rs. %,.2f",
                list.size(), ReportService.totalNet(list)));
    }

    private Employee selected() throws Exception {
        int row = table.getSelectedRow();
        if (row < 0) throw new IllegalStateException("Select an employee in the table first.");
        return manager.find((Integer) model.getValueAt(table.convertRowIndexToModel(row), 0));
    }

    /** Add when old is null, otherwise update. The form stays filled if a value is rejected. */
    private void edit(Employee old) {
        int next = manager.snapshot().stream().mapToInt(Employee::getEmployeeId).max().orElse(100) + 1;
        JComboBox<String> type = new JComboBox<>();
        for (EmployeeType t : EmployeeType.values()) type.addItem(t.getLabel());
        JTextField id = new JTextField(String.valueOf(old == null ? next : old.getEmployeeId()));
        JTextField name = new JTextField(old == null ? "" : old.getName());
        JTextField department = new JTextField(old == null ? "" : old.getDepartment());
        JTextField designation = new JTextField(old == null ? "" : old.getDesignation());
        JTextField salary = new JTextField(old == null ? "" : String.valueOf(old.getBasicSalary()));
        if (old != null) {
            type.setSelectedIndex(old.getType().ordinal());
            type.setEnabled(false);
            id.setEnabled(false);
        }
        Object[] form = {"Type", type, "Employee ID", id, "Name", name, "Department", department,
                "Designation", designation, "Basic salary / stipend (Rs.)", salary};
        while (JOptionPane.showConfirmDialog(frame, form, old == null ? "Add employee" : "Edit employee",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Employee e = EmployeeType.values()[type.getSelectedIndex()].create(
                        Integer.parseInt(id.getText().trim()), name.getText().trim(),
                        manager.canonicalDepartment(department.getText().trim()),
                        designation.getText().trim(), Double.parseDouble(salary.getText().trim()));
                if (old == null) manager.add(e);
                else manager.update(e);
                return;
            } catch (NumberFormatException e) {
                message("ID and salary must be numbers.");
            } catch (Exception e) {
                message(e.getMessage());
            }
        }
    }

    private void delete() throws Exception {
        Employee e = selected();
        if (confirm("Delete " + e.getName() + "?")) manager.delete(e.getEmployeeId());
    }

    private void raise(List<Employee> staff) throws Exception {
        String value = JOptionPane.showInputDialog(frame, "Increment percent (-50 to 100):");
        if (value == null) return;
        Map<Integer, Double> changes = new LinkedHashMap<>();
        for (Employee e : staff) changes.put(e.getEmployeeId(), Double.parseDouble(value.trim()));
        StringBuilder preview = new StringBuilder();
        for (Employee e : manager.previewIncrements(changes)) {
            preview.append(String.format("%s: Rs. %,.2f -> Rs. %,.2f%n", e.getName(),
                    manager.find(e.getEmployeeId()).getBasicSalary(), e.getBasicSalary()));
        }
        if (confirm(preview + "\nApply these changes?")) manager.applyIncrements(changes);
    }

    private void reports() {
        List<Employee> all = manager.snapshot();
        StringBuilder departments = new StringBuilder();
        ReportService.departmentTotals(all).forEach((name, total) ->
                departments.append(String.format("%-22s Rs. %,.2f%n", name, total)));
        text("Reports", "NET PAYROLL BY DEPARTMENT\n" + departments
                + "\nTOP 3 EARNERS\n" + ReportService.table(ReportService.topEarners(all, 3))
                + "\nDEPARTMENT x TYPE\n" + ReportService.matrix(all)
                + "\n" + ReportService.statistics(all));
    }

    private void text(String title, String content) {
        JTextArea area = new JTextArea(content, 22, 90);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(frame, new JScrollPane(area), title, JOptionPane.PLAIN_MESSAGE);
    }

    private boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(frame, question, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void message(String text) { JOptionPane.showMessageDialog(frame, text); }
}
