package pl.empik.catalog.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.empik.catalog.dto.attribute.AttributeSummaryDto;
import pl.empik.catalog.dto.attribute.CreateDictionaryValueRequest;
import pl.empik.catalog.dto.attribute.DictionaryValueDto;
import pl.empik.catalog.service.AttributeDictionaryService;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.Attributes.BASE_PATH)
@RequiredArgsConstructor
@Tag(name = ApiConstants.Attributes.TAG_NAME, description = ApiConstants.Attributes.TAG_DESC)
public class AttributeDictionaryController {

    private final AttributeDictionaryService dictionaryService;

    @GetMapping(ApiConstants.Attributes.DICTIONARY_PATH)
    @Operation(summary = ApiConstants.Attributes.GET_DICTIONARY_ATTRS)
    public List<AttributeSummaryDto> getDictionaryAttributes() {
        return dictionaryService.getDictionaryAttributes();
    }

    @GetMapping(ApiConstants.Attributes.VALUES_PATH)
    @Operation(summary = ApiConstants.Attributes.SEARCH_VALUES)
    public List<DictionaryValueDto> searchDictionaryValues(
            @PathVariable Long attributeId,
            @RequestParam(required = false) String query
    ) {
        return dictionaryService.searchValues(attributeId, query);
    }

    @PostMapping(ApiConstants.Attributes.VALUES_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = ApiConstants.Attributes.ADD_VALUE)
    public DictionaryValueDto addDictionaryValue(
            @PathVariable Long attributeId,
            @Valid @RequestBody CreateDictionaryValueRequest request
    ) {
        return dictionaryService.addValue(attributeId, request);
    }
}