package it.collezionisti.catalog.item;

import jakarta.validation.constraints.NotBlank;

record CoinDetails(
    @NotBlank(message = "Il paese è obbligatorio")
    String country) {
}
