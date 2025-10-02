package com.mannai.itportfolio.Itpedia.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.postgresql.util.PGobject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import org.springframework.scheduling.annotation.Scheduled;
import com.mannai.itportfolio.Itpedia.processor.ITPediaAuthProcessor; 
import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.camel.support.DefaultExchange;
import org.springframework.beans.factory.annotation.Value;

@Service
public class ProductSyncService {

    private final ITPediaAuthProcessor authProcessor;
    private final CamelContext camelContext;
    private final RestTemplate restTemplate = new RestTemplate();
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Logger log = LoggerFactory.getLogger(ProductSyncService.class);

    @Value("${itpedia.api.myProductsUrl}")
    private String myProductsUrl;

    public ProductSyncService(JdbcTemplate jdbcTemplate,
                              ITPediaAuthProcessor authProcessor,
                              CamelContext camelContext) {
        this.jdbcTemplate = jdbcTemplate;
        this.authProcessor = authProcessor;
        this.camelContext = camelContext;
    }

    // Fetch MyProducts API raw response
    public String getMyProductsRaw(String accessToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + accessToken);
            headers.set("Accept", "application/json");

            ResponseEntity<String> response = restTemplate.exchange(
                    myProductsUrl,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    String.class
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("Failed to fetch MyProducts API data", e);
            return null;
        }
    }

    // Sync products: single or all
    public Map<String, Object> syncProducts(String accessToken, String productId) {
        try {
            String apiResponse = getMyProductsRaw(accessToken);
            if (apiResponse == null) {
                return Map.of("error", "Failed to fetch MyProducts API data");
            }

            if (!"all".equalsIgnoreCase(productId)) {
                // --- Single product sync ---
                String resultMessage = performSingleProductUpdate(apiResponse, Long.parseLong(productId));

                String message;
                if (resultMessage.startsWith("SUCCESS")) {
                    message = "Product was successfully updated";
                } else if (resultMessage.startsWith("INFO")) {
                    message = "Product is normalized, no updates needed";
                } else {
                    message = resultMessage; // error or not found
                }

                return Map.of(
                        "productId", Long.parseLong(productId),
                        "message", message
                );

            } else {
                // --- Bulk sync: only "inprogress" products ---
                List<Map<String, Object>> dbProducts = jdbcTemplate.queryForList(
                        "SELECT libproduct_id, product_status, product_details FROM portfolio_prodlib_products WHERE product_status = 'inprogress'"
                );

                if (dbProducts.isEmpty()) {
                    return Map.of("message", "All Products are normalized.");
                }

                JsonNode apiProducts = objectMapper.readTree(apiResponse).path("value");
                Map<Long, String> syncResults = new HashMap<>();

                for (Map<String, Object> dbProduct : dbProducts) {
                    Long libproductId = (Long) dbProduct.get("libproduct_id");
                    String currentStatus = (String) dbProduct.get("product_status");

                    JsonNode matchingProduct = findProductInApiResponse(apiProducts, libproductId);
                    if (matchingProduct != null) {
                        boolean updated = checkAndUpdateProduct(libproductId, currentStatus, matchingProduct);
                        syncResults.put(libproductId, updated ? "Product was successfully updated" : "Product is not normalized yet");
                    } else {
                        syncResults.put(libproductId, "not found in API");
                    }
                }

                return Map.of("syncResults", syncResults);
            }

        } catch (Exception e) {
            return Map.of("error", e.getMessage());
        }
    }

    @Scheduled(fixedRate = 3_600_000) // every 1 hour
    public void scheduledSync() {
        log.info("Starting scheduled product sync...");
        try {
            String accessToken = authProcessor.getAccessToken();
            Map<String, Object> result = syncProducts(accessToken, "all");
            log.info("Scheduled sync result: {}", result);
        } catch (Exception e) {
            log.error("Scheduled sync failed", e);
        }
    }

    private String performSingleProductUpdate(String apiResponse, Long libproductId) throws Exception {
        Map<String, Object> dbProduct;
        try {
            dbProduct = jdbcTemplate.queryForMap(
                    "SELECT libproduct_id, product_name, product_status FROM portfolio_prodlib_products WHERE libproduct_id = ?",
                    libproductId
            );
        } catch (EmptyResultDataAccessException e) {
            return "ERROR: Product not found in DB";
        }

        JsonNode apiProducts = objectMapper.readTree(apiResponse).path("value");
        JsonNode matchingProduct = findProductInApiResponse(apiProducts, libproductId);
        if (matchingProduct == null) {
            return "ERROR: Product not found in API response";
        }

        boolean updated = checkAndUpdateProduct(libproductId, (String) dbProduct.get("product_status"), matchingProduct);
        return updated ? "SUCCESS: Product updated" : "INFO: No update needed";
    }

    private JsonNode findProductInApiResponse(JsonNode apiProducts, Long libproductId) {
        for (JsonNode apiProduct : apiProducts) {
            if (libproductId.equals(apiProduct.path("myProduct_ID").asLong())) {
                return apiProduct;
            }
        }
        return null;
    }

    private boolean checkAndUpdateProduct(Long libproductId, String currentStatus, JsonNode apiProduct) {
        int processingStatusId = apiProduct.path("processingStatus_ID").asInt();
        String newStatus = switch (processingStatusId) {
            case 2 -> "normalized";
            case 3 -> "error";
            case 4 -> "unrecognized";
            default -> "inprogress";
        };

        boolean shouldUpdate = !newStatus.equals(currentStatus);

        if (shouldUpdate) {
            try {
                jdbcTemplate.update(
                        "UPDATE portfolio_prodlib_products SET product_status = ?, product_details = ?::jsonb, updated_at = ?, product_last_synced_date = ? WHERE libproduct_id = ?",
                        newStatus,
                        apiProduct.toString(),
                        OffsetDateTime.now(),
                        OffsetDateTime.now(),
                        libproductId
                );
                log.info("Product updated: libproduct_id={}, status={}", libproductId, newStatus);
                return true;
            } catch (Exception e) {
                log.error("Error updating product", e);
            }
        }
        return false;
    }

    private String fetchAccessToken() throws Exception {
        Exchange exchange = new DefaultExchange(camelContext);
        authProcessor.process(exchange);

        @SuppressWarnings("unchecked")
        Map<String, Object> authResponse = exchange.getMessage().getBody(Map.class);
        if (authResponse == null || !authResponse.containsKey("access_token")) {
            log.error("Failed to fetch access token");
            return null;
        }

        return authResponse.get("access_token").toString();
    }
}

