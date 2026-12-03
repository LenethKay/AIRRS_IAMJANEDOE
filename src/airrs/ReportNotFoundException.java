package airrs;

public class ReportNotFoundException extends AppException {
    public ReportNotFoundException() {
        super("No report matched that tracking code or ID.", 404, "REPORT_NOT_FOUND");
    }

    public ReportNotFoundException(String message) {
        super(message, 404, "REPORT_NOT_FOUND");
    }
}
