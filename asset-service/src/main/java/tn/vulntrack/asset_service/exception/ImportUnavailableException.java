package tn.vulntrack.asset_service.exception;

public class ImportUnavailableException extends RuntimeException {

    private final String scanId;

    public ImportUnavailableException(String scanId, Throwable cause) {
        super("Import could not be requested for scan " + scanId, cause);
        this.scanId = scanId;
    }

    public String getScanId() {
        return scanId;
    }
}