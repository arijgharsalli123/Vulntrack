package tn.vulntrack.asset_service.controller;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import tn.vulntrack.asset_service.exception.AssetNotFoundException;
import tn.vulntrack.asset_service.exception.DuplicateAssetException;
import tn.vulntrack.asset_service.exception.ImportUnavailableException;
import tn.vulntrack.asset_service.exception.ScanUnavailableException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Malformed or unreadable request body (type must be SERVER, WEB_APP or DOCKER_IMAGE)");
    }

    @ExceptionHandler(AssetNotFoundException.class)
    public ProblemDetail handleNotFound(AssetNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(DuplicateAssetException.class)
    public ProblemDetail handleDuplicate(DuplicateAssetException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(ScanUnavailableException.class)
    public ProblemDetail handleScanUnavailable(ScanUnavailableException e) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "scan-service is currently unavailable. Please retry the scan later.");
    }

    @ExceptionHandler(ImportUnavailableException.class)
    public ProblemDetail handleImportUnavailable(ImportUnavailableException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Scan " + e.getScanId()
                        + " was started, but its results could not be sent to vulnerability-service. "
                        + "Retry with POST /api/v1/scan-imports.");

        problem.setProperty("scanId", e.getScanId());
        problem.setProperty("retryEndpoint", "POST /api/v1/scan-imports");

        return problem;
    }
}