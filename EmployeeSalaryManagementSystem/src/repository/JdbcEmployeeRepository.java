package repository;

import exception.DataAccessException;
import exception.InvalidEmployeeDataException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Employee;
import model.EmployeeType;

/** CRUD through JDBC. Every value is bound with PreparedStatement parameters. */
public class JdbcEmployeeRepository implements EmployeeRepository {
    private final String url, user, password;

    public JdbcEmployeeRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
        try (Connection con = connect(); Statement st = con.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS employees ("
                    + "id INT PRIMARY KEY, type VARCHAR(10) NOT NULL, name VARCHAR(40) NOT NULL, "
                    + "department VARCHAR(30) NOT NULL, designation VARCHAR(30) NOT NULL, "
                    + "basic_salary DECIMAL(12,2) NOT NULL)");
        } catch (SQLException e) {
            throw new DataAccessException("Could not open the database", e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public List<Employee> loadAll() {
        List<Employee> result = new ArrayList<>();
        String sql = "SELECT id, type, name, department, designation, basic_salary FROM employees ORDER BY id";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(EmployeeType.parse(rs.getString("type")).create(rs.getInt("id"),
                        rs.getString("name"), rs.getString("department"),
                        rs.getString("designation"), rs.getDouble("basic_salary")));
            }
        } catch (SQLException | InvalidEmployeeDataException e) {
            throw new DataAccessException("Could not load employees", e);
        }
        return result;
    }

    @Override
    public void add(Employee e) {
        execute("INSERT INTO employees (type, name, department, designation, basic_salary, id) "
                + "VALUES (?, ?, ?, ?, ?, ?)", e);
    }

    @Override
    public void update(Employee e) {
        execute("UPDATE employees SET type = ?, name = ?, department = ?, designation = ?, "
                + "basic_salary = ? WHERE id = ?", e);
    }

    /** INSERT and UPDATE above list their parameters in the same order. */
    private void execute(String sql, Employee e) {
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, e.getType().name());
            ps.setString(2, e.getName());
            ps.setString(3, e.getDepartment());
            ps.setString(4, e.getDesignation());
            ps.setDouble(5, e.getBasicSalary());
            ps.setInt(6, e.getEmployeeId());
            if (ps.executeUpdate() != 1) throw new DataAccessException("No database row was changed.");
        } catch (SQLException ex) {
            throw new DataAccessException("Could not save employee " + e.getEmployeeId(), ex);
        }
    }

    @Override
    public void delete(int employeeId) {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM employees WHERE id = ?")) {
            ps.setInt(1, employeeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete employee " + employeeId, e);
        }
    }

    @Override
    public String describe() { return "database " + url; }
}
