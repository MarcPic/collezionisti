package it.collezionisti.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApiDocumentationTest {

    @Autowired
    private MockMvcTester http;

    @Test
    void showsTheDocumentationPage() {
        MvcTestResult response = http.get().uri("/swagger-ui/index.html").exchange();

        assertThat(response).hasStatus(HttpStatus.OK);
    }

    @Test
    void describesSuccessAndErrorResponses() {
        MvcTestResult response = http.get().uri("/v3/api-docs").exchange();

        assertThat(response).bodyJson()
                .extractingPath("$.paths['/api/v1/items/{id}'].get.responses").asMap()
                .containsOnlyKeys("200", "400", "404");
    }

    @Test
    void describesPageParametersOneByOne() {
        MvcTestResult response = http.get().uri("/v3/api-docs").exchange();

        assertThat(response).bodyJson()
                .extractingPath("$.paths['/api/v1/items'].get.parameters[*].name").asArray()
                .containsExactly("page", "size", "sort");
    }
}
