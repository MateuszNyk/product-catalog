package pl.empik.catalog.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 404 Not Found
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "Category not found: %s"),
    ATTRIBUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "Attribute not found: %s"),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Product not found: %s"),

    // 400 Bad Request
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Invalid input data"),
    INVALID_ATTRIBUTE_TYPE(HttpStatus.BAD_REQUEST, "Attribute '%s' does not support this operation"),
    INVALID_ATTRIBUTE_VALUE(HttpStatus.BAD_REQUEST, "Invalid value for attribute '%s'"),
    PRODUCT_INCOMPLETE_FOR_ACTIVE(HttpStatus.BAD_REQUEST, "Product cannot be ACTIVE until all required attributes are filled"),

    // 409 Conflict
    OPTIMISTIC_LOCK_CONFLICT(HttpStatus.CONFLICT, "Record was modified by another user. Please refresh and try again."),
    DUPLICATE_EAN(HttpStatus.CONFLICT, "Product with EAN '%s' already exists"),
    DUPLICATE_DICTIONARY_VALUE(HttpStatus.CONFLICT, "Dictionary value '%s' already exists");

    private final HttpStatus status;
    private final String messageTemplate;

    public String formatMessage(Object... args) {
        if (args == null || args.length == 0) {
            return messageTemplate;
        }
        return String.format(messageTemplate, args);
    }
}