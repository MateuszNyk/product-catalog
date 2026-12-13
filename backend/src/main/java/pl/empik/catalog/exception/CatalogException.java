package pl.empik.catalog.exception;

import lombok.Getter;

@Getter
public class CatalogException extends RuntimeException {

    private final ErrorCode errorCode;

    public CatalogException(ErrorCode errorCode) {
        super(errorCode.getMessageTemplate());
        this.errorCode = errorCode;
    }

    public CatalogException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
    }

    public static CatalogException of(ErrorCode errorCode, Object... args) {
        return new CatalogException(errorCode, errorCode.formatMessage(args));
    }
}