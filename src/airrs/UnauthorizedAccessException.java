package airrs;

public class UnauthorizedAccessException extends AppException {
    public UnauthorizedAccessException() {
        super("You do not have permission to perform this action.", 403, "UNAUTHORIZED_ACCESS");
    }

    public UnauthorizedAccessException(String message) {
        super(message, 403, "UNAUTHORIZED_ACCESS");
    }
}
