package exception;

/** Checked exception: Employee data failed validation. */
public class InvalidEmployeeDataException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidEmployeeDataException(String message) {
        super(message);
    }
}
