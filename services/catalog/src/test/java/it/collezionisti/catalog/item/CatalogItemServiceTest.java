package it.collezionisti.catalog.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CatalogItemServiceTest {

    private final CatalogItemRepository repository = mock(CatalogItemRepository.class);
    private final CatalogItemService service = new CatalogItemService(repository);

    @Test
    void removesSpacesAroundTheName() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        OriginalValue value = new OriginalValue(new BigDecimal("2"), "euro");
        CatalogItemRequest request = new CatalogItemRequest(
                "  2 euro ", Category.COIN, 2015, value, new CoinDetails("Italia"), null);

        CatalogItem item = service.create(request);

        assertThat(item.name()).isEqualTo("2 euro");
    }

    @Test
    void rejectsAnItemWithoutTheDetailsOfItsCategory() {
        assertInvalid(Category.COIN, null, null);
        assertInvalid(Category.MANGA, null, null);
    }

    @Test
    void rejectsDetailsOfAnotherCategory() {
        CoinDetails coin = new CoinDetails("Italia");
        MangaDetails manga = new MangaDetails(1, "Star Comics");

        assertInvalid(Category.COIN, null, manga);
        assertInvalid(Category.MANGA, coin, null);
        assertInvalid(Category.COIN, coin, manga);
        assertInvalid(Category.MANGA, coin, manga);
    }

    private void assertInvalid(Category category, CoinDetails coin, MangaDetails manga) {
        OriginalValue value = new OriginalValue(new BigDecimal("2"), "euro");
        CatalogItemRequest request = new CatalogItemRequest("2 euro", category, 2015, value, coin, manga);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(InvalidCatalogItemException.class);
        verify(repository, never()).save(any());
    }
}
