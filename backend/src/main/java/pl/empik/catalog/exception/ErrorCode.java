package pl.empik.catalog.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 404 Not Found
    ATTRIBUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "Attribute not found: %s"),
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "Category not found: %s"),
    INVALID_BULK_REQUEST(HttpStatus.BAD_REQUEST, "Bulk update requires target products and at least one operation"),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Product not found: %s"),

    // 400 Bad Request
    INVALID_ATTRIBUTE_TYPE(HttpStatus.BAD_REQUEST, "Attribute '%s' does not support this operation"),
    INVALID_ATTRIBUTE_VALUE(HttpStatus.BAD_REQUEST, "Invalid value for attribute '%s'"),
    INVALID_ATTRIBUTE_FOR_CATEGORY(HttpStatus.BAD_REQUEST, "Attribute '%s' is not allowed in selected category"),
    PRODUCT_INCOMPLETE_FOR_ACTIVE(HttpStatus.BAD_REQUEST, "Product cannot be ACTIVE until all required attributes are filled"),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Invalid input data"),

    // 409 Conflict
    DUPLICATE_EAN(HttpStatus.CONFLICT, "Product with EAN '%s' already exists"),
    DUPLICATE_DICTIONARY_VALUE(HttpStatus.CONFLICT, "Dictionary value '%s' already exists"),
    OPTIMISTIC_LOCK_CONFLICT(HttpStatus.CONFLICT, "Record was modified by another user. Please refresh and try again.");

    private final HttpStatus status;
    private final String messageTemplate;

    public String formatMessage(Object... args) {
        if (args == null || args.length == 0) {
            return messageTemplate;
        }
        return String.format(messageTemplate, args);
    }
}