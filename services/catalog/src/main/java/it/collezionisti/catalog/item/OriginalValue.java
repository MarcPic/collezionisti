package it.collezionisti.catalog.item;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

record OriginalValue(
    @NotNull(message = "L'importo è obbligatorio")
    @Positive(message = "L'importo deve essere maggiore di zero")
    BigDecimal amount,

    @NotBlank(message = "La valuta è obbligatoria")
    String currency) {
}
