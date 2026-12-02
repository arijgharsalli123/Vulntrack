package tn.vulntrack.asset_service.exception;

public class DuplicateAssetException extends RuntimeException {

    public DuplicateAssetException(String name) {
        super("An asset named '" + name + "' already exists");
    }
}
