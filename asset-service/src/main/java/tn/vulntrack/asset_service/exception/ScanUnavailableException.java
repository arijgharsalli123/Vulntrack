package tn.vulntrack.asset_service.exception;

public class ScanUnavailableException extends RuntimeException {
    public ScanUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}