package pl.empik.catalog.dto.category;

import java.util.List;

public record CategoryTreeNodeDto(
        Long id,
        String name,
        String path,
        short level,
        List<CategoryTreeNodeDto> children
) {
}