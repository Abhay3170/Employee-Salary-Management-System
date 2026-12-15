package exception;

/** Checked exception: An employee with the same ID already exists. */
public class DuplicateEmployeeException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateEmployeeException(String message) {
        super(message);
    }
}
