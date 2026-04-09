package com.syscom.car.carshop.adapter.out.catalog;

import com.syscom.car.carshop.config.CatalogClientProperties;
import com.syscom.car.carshop.domain.exception.CatalogIntegrationException;
import com.syscom.car.carshop.domain.exception.ProductNotFoundException;
import com.syscom.car.carshop.domain.model.CatalogProduct;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("CatalogGraphQlClient - Unit tests")
class CatalogGraphQlClientTest {

    @Test
    @DisplayName("Should fetch product from catalog and map response")
    void fetchById_ShouldMapCatalogResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://catalog.local").build();
        CatalogClientProperties properties = new CatalogClientProperties(
                "http://catalog.local",
                "/graphql",
                Duration.ofSeconds(1),
                Duration.ofSeconds(1));
        CatalogGraphQlClient gateway = new CatalogGraphQlClient(client, properties);

        server.expect(requestTo("http://catalog.local/graphql"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess("""
                        {
                          "data": {
                            "productById": {
                              "productoId": "SKU-1",
                              "modelo": "XPS",
                              "titulo": "Laptop",
                              "marca": "Dell",
                              "imgPortada": "https://img",
                              "precios": {
                                "precioLista": 1200.00,
                                "precioEspecial": 1150.00,
                                "precioDescuentos": 999.99
                              }
                            }
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        CatalogProduct product = gateway.fetchById("SKU-1", "access-token");

        assertThat(product.product().productId()).isEqualTo("SKU-1");
        assertThat(product.product().title()).isEqualTo("Laptop");
        assertThat(product.prices().price1AmountCents()).isEqualTo(120_000L);
        assertThat(product.prices().priceDescuentoAmountCents()).isEqualTo(99_999L);
        server.verify();
    }

    @Test
    @DisplayName("Should throw ProductNotFoundException when catalog returns null product")
    void fetchById_ShouldThrowNotFound_WhenProductIsMissing() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://catalog.local").build();
        CatalogGraphQlClient gateway = new CatalogGraphQlClient(
                client,
                new CatalogClientProperties("http://catalog.local", "/graphql", Duration.ofSeconds(1), Duration.ofSeconds(1)));

        server.expect(requestTo("http://catalog.local/graphql"))
                .andRespond(withSuccess("""
                        {
                          "data": {
                            "productById": null
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> gateway.fetchById("SKU-1", "access-token"))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Producto no encontrado");
    }

    @Test
    @DisplayName("Should throw CatalogIntegrationException when GraphQL returns errors")
    void fetchById_ShouldThrowIntegrationException_WhenGraphQlHasErrors() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.baseUrl("http://catalog.local").build();
        CatalogGraphQlClient gateway = new CatalogGraphQlClient(
                client,
                new CatalogClientProperties("http://catalog.local", "/graphql", Duration.ofSeconds(1), Duration.ofSeconds(1)));

        server.expect(requestTo("http://catalog.local/graphql"))
                .andRespond(withSuccess("""
                        {
                          "errors": [
                            {
                              "message": "catalog-unavailable"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> gateway.fetchById("SKU-1", "access-token"))
                .isInstanceOf(CatalogIntegrationException.class)
                .hasMessage("catalog-unavailable");
    }
}
