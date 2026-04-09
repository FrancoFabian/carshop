package com.syscom.car.carshop.adapter.out.catalog;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.syscom.car.carshop.config.CatalogClientProperties;
import com.syscom.car.carshop.domain.exception.CatalogIntegrationException;
import com.syscom.car.carshop.domain.exception.ProductNotFoundException;
import com.syscom.car.carshop.domain.model.CatalogProduct;
import com.syscom.car.carshop.domain.model.MoneyUtils;
import com.syscom.car.carshop.domain.model.PriceSnapshot;
import com.syscom.car.carshop.domain.model.ProductSnapshot;
import com.syscom.car.carshop.domain.port.out.CatalogProductGateway;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class CatalogGraphQlClient implements CatalogProductGateway {

    private static final String PRODUCT_BY_ID_QUERY = """
            query ProductById($productoId: ID!) {
              productById(productoId: $productoId) {
                productoId
                modelo
                titulo
                marca
                imgPortada
                precios {
                  precioLista
                  precioEspecial
                  precioDescuentos
                }
              }
            }
            """;

    private final RestClient restClient;
    private final CatalogClientProperties properties;

    public CatalogGraphQlClient(RestClient catalogRestClient, CatalogClientProperties properties) {
        this.restClient = catalogRestClient;
        this.properties = properties;
    }

    @Override
    public CatalogProduct fetchById(String productId, String accessToken) {
        try {
            GraphQlResponse response = restClient.post()
                    .uri(properties.graphqlPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + accessToken)
                    .body(new GraphQlRequest(PRODUCT_BY_ID_QUERY, Map.of("productoId", productId)))
                    .retrieve()
                    .body(GraphQlResponse.class);

            if (response == null) {
                throw new CatalogIntegrationException("Catalogo sin respuesta");
            }
            if (response.errors != null && !response.errors.isEmpty()) {
                throw new CatalogIntegrationException(resolveGraphQlError(response.errors));
            }
            if (response.data == null || response.data.productById == null) {
                throw new ProductNotFoundException("Producto no encontrado");
            }
            if (response.data.productById.precios == null || response.data.productById.precios.precioLista == null) {
                throw new CatalogIntegrationException("Catalogo sin precio utilizable");
            }

            ProductData product = response.data.productById;
            long precioListaAmountCents = MoneyUtils.toCents(product.precios.precioLista);

            return new CatalogProduct(
                    new ProductSnapshot(
                            product.productoId,
                            product.titulo,
                            product.marca,
                            product.modelo,
                            product.imgPortada),
                    new PriceSnapshot(
                            "MXN",
                            precioListaAmountCents,
                            product.precios.precioEspecial == null ? null : MoneyUtils.toCents(product.precios.precioEspecial),
                            product.precios.precioDescuentos == null ? null : MoneyUtils.toCents(product.precios.precioDescuentos),
                            precioListaAmountCents));
        } catch (ProductNotFoundException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new CatalogIntegrationException("Error al consultar catalogo", ex);
        }
    }

    private String resolveGraphQlError(List<GraphQlError> errors) {
        return errors.stream()
                .map(GraphQlError::message)
                .filter(message -> message != null && !message.isBlank())
                .findFirst()
                .orElse("Error al consultar catalogo");
    }

    public record GraphQlRequest(
            String query,
            Map<String, Object> variables) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GraphQlResponse {
        public Data data;
        public List<GraphQlError> errors;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Data {
        public ProductData productById;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductData {
        public String productoId;
        public String modelo;
        public String titulo;
        public String marca;
        public String imgPortada;
        public PriceData precios;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PriceData {
        public Double precioLista;
        public Double precioEspecial;
        public Double precioDescuentos;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GraphQlError(String message) {
    }
}
