package it.collezionisti.catalog.item;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record CatalogItemRequest(
        @NotBlank(message = "Il nome è obbligatorio") String name,
        @NotNull(message = "La categoria è obbligatoria") Category category,
        Integer year,
        @NotNull(message = "Il valore originale è obbligatorio") @Valid OriginalValue originalValue,
        @Valid CoinDetails coin,
        @Valid MangaDetails manga) {
}
