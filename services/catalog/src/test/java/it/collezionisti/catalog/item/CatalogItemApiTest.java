package it.collezionisti.catalog.item;

import static org.assertj.core.api.Assertions.assertThat;

import it.collezionisti.catalog.TestcontainersConfiguration;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogItemApiTest {

    @Autowired
    private MockMvcTester http;

    @Autowired
    private CatalogItemRepository repository;

    @BeforeEach
    void startWithoutItems() {
        repository.deleteAll();
    }

    @Test
    void savesAnItem() {
        MvcTestResult response = post("""
                {
                  "name": "2 euro",
                  "category": "COIN",
                  "year": 2015,
                  "originalValue": { "amount": 2, "currency": "euro" },
                  "coin": { "country": "Italia" }
                }
                """);

        assertThat(response).hasStatus(HttpStatus.CREATED);
        assertThat(response).bodyJson().extractingPath("$.name").isEqualTo("2 euro");
        assertThat(response).bodyJson().extractingPath("$.coin.country").isEqualTo("Italia");
        assertThat(repository.findAll())
                .extracting(CatalogItem::coin)
                .containsExactly(new CoinDetails("Italia"));
    }

    @Test
    void savesAnItemWithoutYear() {
        MvcTestResult response = post("""
                {
                  "name": "One Piece 1",
                  "category": "MANGA",
                  "originalValue": { "amount": 5.20, "currency": "euro" },
                  "manga": { "volume": 1, "publisher": "Star Comics" }
                }
                """);

        assertThat(response).hasStatus(HttpStatus.CREATED);
        assertThat(response).bodyJson().extractingPath("$.manga.volume").isEqualTo(1);
        assertThat(repository.findAll())
                .extracting(CatalogItem::manga)
                .containsExactly(new MangaDetails(1, "Star Comics"));
    }

    @Test
    void rejectsAnItemWithoutRequiredFields() {
        MvcTestResult response = post("{}");

        assertRejected(response,
                "Il nome è obbligatorio. Il valore originale è obbligatorio. La categoria è obbligatoria");
    }

    @Test
    void rejectsAnInvalidOriginalValue() {
        MvcTestResult response = post("""
                {
                  "name": "2 euro",
                  "category": "COIN",
                  "originalValue": { "amount": 0, "currency": " " }
                }
                """);

        assertRejected(response, "L'importo deve essere maggiore di zero. La valuta è obbligatoria");
    }

    @Test
    void rejectsACoinWithoutCountry() {
        MvcTestResult response = post("""
                {
                  "name": "2 euro",
                  "category": "COIN",
                  "originalValue": { "amount": 2, "currency": "euro" },
                  "coin": { "country": " " }
                }
                """);

        assertRejected(response, "Il paese è obbligatorio");
    }

    @Test
    void rejectsInvalidMangaDetails() {
        MvcTestResult response = post("""
                {
                  "name": "One Piece 1",
                  "category": "MANGA",
                  "originalValue": { "amount": 5.20, "currency": "euro" },
                  "manga": { "volume": -1 }
                }
                """);

        assertRejected(response, "Il volume non può essere negativo. L'editore è obbligatorio");
    }

    @Test
    void rejectsDetailsThatDoNotMatchTheCategory() {
        MvcTestResult response = post("""
                {
                  "name": "2 euro",
                  "category": "COIN",
                  "originalValue": { "amount": 2, "currency": "euro" }
                }
                """);

        assertRejected(response, "Una moneta richiede solo il gruppo coin, un manga solo il gruppo manga");
    }

    @Test
    void rejectsAnUnknownCategory() {
        MvcTestResult response = post("""
                {
                  "name": "Fiat 500",
                  "category": "CAR",
                  "originalValue": { "amount": 1, "currency": "euro" }
                }
                """);

        assertRejected(response,
                "La richiesta non è leggibile: controlla il formato JSON e i valori inviati");
    }

    @Test
    void readsAnItem() {
        OriginalValue value = new OriginalValue(new BigDecimal("2"), "euro");
        CatalogItem saved = repository.save(
                new CatalogItem(null, "2 euro", Category.COIN, 2015, value, new CoinDetails("Italia"), null));

        MvcTestResult response = get(saved.id());

        assertThat(response).hasStatus(HttpStatus.OK);
        assertThat(response).bodyJson().extractingPath("$.name").isEqualTo("2 euro");
    }

    @Test
    void readsAnItemSavedBeforeDetailsExisted() {
        OriginalValue value = new OriginalValue(new BigDecimal("2"), "euro");
        CatalogItem saved = repository.save(
                new CatalogItem(null, "2 euro", Category.COIN, 2015, value, null, null));

        MvcTestResult response = get(saved.id());

        assertThat(response).hasStatus(HttpStatus.OK);
        assertThat(response).bodyJson().extractingPath("$.coin").isNull();
    }

    @Test
    void answersNotFoundForAnUnknownItem() {
        MvcTestResult response = get("42");

        assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(response).bodyJson().extractingPath("$.detail").isEqualTo("Nessuna scheda con id: 42");
    }

    @Test
    void listsItemsInPagesOrderedByName() {
        saveItemNamed("C");
        saveItemNamed("A");
        saveItemNamed("B");

        MvcTestResult firstPage = list("?page=0&size=2");
        MvcTestResult secondPage = list("?page=1&size=2");

        assertThat(firstPage).hasStatus(HttpStatus.OK);
        assertThat(firstPage).bodyJson().extractingPath("$.content[*].name").asArray().containsExactly("A", "B");
        assertThat(firstPage).bodyJson().extractingPath("$.page.totalElements").isEqualTo(3);
        assertThat(secondPage).bodyJson().extractingPath("$.content[*].name").asArray().containsExactly("C");
    }

    @Test
    void listsNothingWhenThereAreNoItems() {
        MvcTestResult response = list("");

        assertThat(response).hasStatus(HttpStatus.OK);
        assertThat(response).bodyJson().extractingPath("$.content").asArray().isEmpty();
        assertThat(response).bodyJson().extractingPath("$.page.size").isEqualTo(20);
    }

    @Test
    void limitsThePageSize() {
        MvcTestResult response = list("?size=100000");

        assertThat(response).bodyJson().extractingPath("$.page.size").isEqualTo(100);
    }

    @Test
    void replacesAnItem() {
        CatalogItem saved = saveItemNamed("2 eruo");

        MvcTestResult response = put(saved.id(), """
                {
                  "name": " 2 euro ",
                  "category": "COIN",
                  "originalValue": { "amount": 2, "currency": "euro" },
                  "coin": { "country": "Italia" }
                }
                """);

        assertThat(response).hasStatus(HttpStatus.OK);
        assertThat(repository.findAll()).hasSize(1);
        CatalogItem updated = repository.findById(saved.id()).orElseThrow();
        assertThat(updated.name()).isEqualTo("2 euro");
        assertThat(updated.year()).isNull();
    }

    @Test
    void doesNotCreateAnItemWhenReplacingAnUnknownOne() {
        MvcTestResult response = put("42", """
                {
                  "name": "2 euro",
                  "category": "COIN",
                  "originalValue": { "amount": 2, "currency": "euro" },
                  "coin": { "country": "Italia" }
                }
                """);

        assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(repository.count()).isZero();
    }

    @Test
    void keepsTheItemWhenTheNewDataIsInvalid() {
        CatalogItem saved = saveItemNamed("2 euro");

        MvcTestResult response = put(saved.id(), "{}");

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(repository.findAll()).containsExactly(saved);
    }

    @Test
    void keepsTheItemWhenTheNewDetailsDoNotMatchTheCategory() {
        CatalogItem saved = saveItemNamed("2 euro");

        MvcTestResult response = put(saved.id(), """
                {
                  "name": "2 euro",
                  "category": "MANGA",
                  "originalValue": { "amount": 2, "currency": "euro" },
                  "coin": { "country": "Italia" }
                }
                """);

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(repository.findAll()).containsExactly(saved);
    }

    @Test
    void deletesAnItem() {
        CatalogItem saved = saveItemNamed("2 euro");

        MvcTestResult response = delete(saved.id());

        assertThat(response).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(repository.count()).isZero();
    }

    @Test
    void keepsOtherItemsWhenDeletingAnUnknownOne() {
        saveItemNamed("2 euro");

        MvcTestResult response = delete("42");

        assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void findsItemsByPartOfTheName() {
        saveItemNamed("2 euro");
        saveItemNamed("1 Euro");
        saveItemNamed("One Piece 1");

        MvcTestResult response = search(" EURO ");

        assertThat(response).hasStatus(HttpStatus.OK);
        assertThat(response).bodyJson().extractingPath("$.content[*].name").asArray()
                .containsExactly("1 Euro", "2 euro");
    }

    @Test
    void findsNothingWhenNoNameMatches() {
        saveItemNamed("2 euro");

        MvcTestResult response = search("lira");

        assertThat(response).hasStatus(HttpStatus.OK);
        assertThat(response).bodyJson().extractingPath("$.content").asArray().isEmpty();
    }

    @Test
    void dividesSearchResultsInPages() {
        saveItemNamed("2 euro");
        saveItemNamed("1 euro");

        MvcTestResult response = list("/search?name=euro&page=1&size=1");

        assertThat(response).bodyJson().extractingPath("$.content[*].name").asArray().containsExactly("2 euro");
        assertThat(response).bodyJson().extractingPath("$.page.totalElements").isEqualTo(2);
    }

    @Test
    void rejectsASearchWithoutName() {
        assertThat(list("/search")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private CatalogItem saveItemNamed(String name) {
        OriginalValue value = new OriginalValue(new BigDecimal("2"), "euro");
        return repository.save(
                new CatalogItem(null, name, Category.COIN, 2015, value, new CoinDetails("Italia"), null));
    }

    private MvcTestResult list(String query) {
        return http.get().uri("/api/v1/items" + query).exchange();
    }

    private MvcTestResult search(String name) {
        return http.get().uri("/api/v1/items/search?name={name}", name).exchange();
    }

    private MvcTestResult get(String id) {
        return http.get().uri("/api/v1/items/{id}", id).exchange();
    }

    private MvcTestResult post(String json) {
        return http.post().uri("/api/v1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private MvcTestResult put(String id, String json) {
        return http.put().uri("/api/v1/items/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private MvcTestResult delete(String id) {
        return http.delete().uri("/api/v1/items/{id}", id).exchange();
    }

    private void assertRejected(MvcTestResult response, String explanation) {
        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.detail").isEqualTo(explanation);
        assertThat(repository.count()).isZero();
    }
}
