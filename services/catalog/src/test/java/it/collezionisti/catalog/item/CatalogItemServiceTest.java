package it.collezionisti.catalog.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
        CatalogItemRequest request = new CatalogItemRequest("  2 euro ", Category.COIN, 2015, value);

        CatalogItem item = service.create(request);

        assertThat(item.name()).isEqualTo("2 euro");
    }
}
