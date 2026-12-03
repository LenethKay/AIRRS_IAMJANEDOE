package airrs;

public class InvalidReportException extends AppException {
    public InvalidReportException(String message) {
        super(message, 400, "INVALID_REPORT");
    }
}
