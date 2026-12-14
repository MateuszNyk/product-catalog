package pl.empik.catalog.entity;

import pl.empik.catalog.exception.CatalogException;
import pl.empik.catalog.exception.ErrorCode;

import java.math.BigDecimal;

public enum AttributeDataType {
    TEXT {
        @Override
        public void validateScalar(String raw, String attributeCode) {
            // Dowolny niepusty tekst jest poprawny
        }
    },
    NUMBER {
        @Override
        public void validateScalar(String raw, String attributeCode) {
            try {
                new BigDecimal(raw);
            } catch (NumberFormatException e) {
                throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_VALUE, attributeCode);
            }
        }
    },
    BOOLEAN {
        @Override
        public void validateScalar(String raw, String attributeCode) {
            boolean valid = Boolean.TRUE.toString().equalsIgnoreCase(raw)
                    || Boolean.FALSE.toString().equalsIgnoreCase(raw);
            if (!valid) {
                throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_VALUE, attributeCode);
            }
        }
    },
    DICTIONARY {
        @Override
        public void validateScalar(String raw, String attributeCode) {
            throw CatalogException.of(ErrorCode.INVALID_ATTRIBUTE_TYPE, attributeCode);
        }
    };

    public abstract void validateScalar(String raw, String attributeCode);
}