package it.collezionisti.catalog.item;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/items")
class CatalogItemController {

    private final CatalogItemService service;

    CatalogItemController(CatalogItemService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CatalogItemResponse create(@Valid @RequestBody CatalogItemRequest request) {
        CatalogItem item = service.create(request);
        CatalogItemResponse response = CatalogItemResponse.from(item);
        return response;
    }

    @GetMapping("/{id}")
    CatalogItemResponse findById(@PathVariable String id) {
        CatalogItem item = service.findById(id);
        return CatalogItemResponse.from(item);
    }

    @GetMapping
    PagedModel<CatalogItemResponse> findAll(
            @ParameterObject @PageableDefault(size = 20, sort = {"name", "id"}) Pageable pageable) {
        Page<CatalogItem> items = service.findAll(pageable);
        Page<CatalogItemResponse> responses = items.map(item -> CatalogItemResponse.from(item));
        return new PagedModel<>(responses);
    }

    @GetMapping("/search")
    PagedModel<CatalogItemResponse> findByName(
            @RequestParam String name,
            @ParameterObject @PageableDefault(size = 20, sort = {"name", "id"}) Pageable pageable) {
        Page<CatalogItem> items = service.findByName(name, pageable);
        Page<CatalogItemResponse> responses = items.map(item -> CatalogItemResponse.from(item));
        return new PagedModel<>(responses);
    }

    @PutMapping("/{id}")
    CatalogItemResponse update(@PathVariable String id, @Valid @RequestBody CatalogItemRequest request) {
        CatalogItem item = service.update(id, request);
        return CatalogItemResponse.from(item);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id) {
        service.delete(id);
    }
}
