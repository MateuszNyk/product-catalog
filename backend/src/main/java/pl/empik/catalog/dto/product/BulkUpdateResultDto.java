package pl.empik.catalog.dto.product;

import java.util.List;

public record BulkUpdateResultDto(
        int totalMatched,
        int updatedCount,
        int skippedCount,
        List<String> sampleErrors
) {
}