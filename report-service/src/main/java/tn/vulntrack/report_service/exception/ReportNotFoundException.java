package tn.vulntrack.report_service.exception;

public class ReportNotFoundException extends RuntimeException {

    public ReportNotFoundException(String id) {
        super("Report not found: " + id);
    }
}