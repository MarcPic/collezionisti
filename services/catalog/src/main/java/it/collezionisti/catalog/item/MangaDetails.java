package it.collezionisti.catalog.item;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

record MangaDetails(
    @NotNull(message = "Il volume è obbligatorio")
    @PositiveOrZero(message = "Il volume non può essere negativo")
    Integer volume,

    @NotBlank(message = "L'editore è obbligatorio")
    String publisher) {
}
