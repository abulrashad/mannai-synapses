package com.mannai.itportfolio.Itpedia.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.time.OffsetDateTime;
import java.util.*;

@Service
public class BulkEntryService {

    private final JdbcTemplate jdbcTemplate;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${itpedia.api.bulkEntryUrl}")
    private String bulkEntryUrl;

    public BulkEntryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.restTemplate = new RestTemplate();
    }

    public String sendBulkEntry(String accessToken) throws Exception {
        String sql =
            "SELECT cd.component_id, cd.component_name, cp.source_property_key, cp.source_property_value " +
            "FROM public.portfolio_sourceapp_componentdetails cd " +
            "INNER JOIN public.portfolio_sourceapp_componentproperties cp " +
            "ON cd.component_id = cp.component_id " +
            "WHERE cd.push_status = 'pending'";

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
      if (rows.isEmpty()) {
    return "{ \"response\": { \"status\": \"success\", \"message\": \"No new components found from Abacus\" } }";
}


        // Group rows by component_id
        Map<Integer, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Integer componentId = (Integer) row.get("component_id");
            grouped.computeIfAbsent(componentId, k -> new ArrayList<>()).add(row);
        }

        List<Map<String, Object>> products = new ArrayList<>();
        List<Integer> processedComponentIds = new ArrayList<>();

        for (Map.Entry<Integer, List<Map<String, Object>>> entry : grouped.entrySet()) {
            Integer componentId = entry.getKey();
            List<Map<String, Object>> productRows = entry.getValue();

            String productName = Objects.toString(productRows.get(0).get("component_name"), "").trim();
            Map<String, Object> product = new LinkedHashMap<>();
            product.put("productName", productName.isEmpty() ? "Unknown Product" : productName);
            product.put("manufacturerName", "Unknown");
            product.put("manufacturerPartNo", "NA");
            product.put("unspsc", "");
            product.put("categoryName", "");
            product.put("version", "");
            product.put("edition", "");
            product.put("platform", "");
            product.put("model", "");
            product.put("language", "");
            product.put("installations", 0);
            product.put("purl", "");
            product.put("custom_ID", "");
            product.put("attributes", List.of(Map.of("key", "", "value", "")));

            // Process DB values
            for (Map<String, Object> row : productRows) {
                String key = Objects.toString(row.get("source_property_key"), "").trim();
                String value = Objects.toString(row.get("source_property_value"), "").trim();
                String[] parts = key.split("\\|");
                String cleanKey = parts[parts.length - 1];

                String actualValue = "";
                try {
                    JsonNode node = objectMapper.readTree(value);
                    if (node.has("Value")) actualValue = node.get("Value").asText("");
                } catch (Exception e) {
                    actualValue = value;
                }

                switch (cleanKey) {
                    case "Supplier" -> { if (!actualValue.isEmpty()) product.put("manufacturerName", actualValue); }
                    case "ManufacturerPartNumber" -> { if (!actualValue.isEmpty()) product.put("manufacturerPartNo", actualValue); }
                    case "Category" -> product.put("categoryName", actualValue);
                    case "Version" -> product.put("version", actualValue);
                    case "Edition" -> product.put("edition", actualValue);
                    case "OS" -> product.put("platform", actualValue);
                    case "Model" -> product.put("model", actualValue);
                    case "Language" -> product.put("language", actualValue);
                }
            }

            products.add(product);
            processedComponentIds.add(componentId);
        }

        // Convert to JSON
        String finalJson = objectMapper.writeValueAsString(products);
        System.out.println("Payload: " + finalJson);

        // Prepare headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + accessToken);
        HttpEntity<String> request = new HttpEntity<>(finalJson, headers);

        try {
            // 1️⃣ Post Bulk Entry
            ResponseEntity<String> response = restTemplate.postForEntity(bulkEntryUrl, request, String.class);
            System.out.println("Bulk Entry API Response: " + response.getBody());

            // 2️⃣ Update push_status = 'success'
            String updateSql = "UPDATE public.portfolio_sourceapp_componentdetails SET push_status = 'success' WHERE component_id = ?";
            for (Integer compId : processedComponentIds) {
                jdbcTemplate.update(updateSql, compId);
            }

            // 3️⃣ Parse Bulk Entry response to get myProduct_ID
            JsonNode respNode = objectMapper.readTree(response.getBody());
            List<String> myProductIds = new ArrayList<>();

            // Use myProduct_ID_Custom_ID_Mappings
            JsonNode mappings = respNode.path("response").path("myProduct_ID_Custom_ID_Mappings");
            if (mappings.isArray()) {
                for (JsonNode node : mappings) {
                    if (node.has("myProduct_ID")) {
                        myProductIds.add(node.get("myProduct_ID").asText());
                    }
                }
            }

            if (myProductIds.isEmpty()) {
                // Fallback to upsertedIDs
                String upserted = respNode.path("response").path("upsertedIDs").asText();
                if (!upserted.isEmpty()) {
                    myProductIds.addAll(Arrays.asList(upserted.split(",")));
                }
            }

            // 4️⃣ Call GET /MyProducts API for each myProduct_ID
            for (String prodId : myProductIds) {
                String getUrl = "https://itpedia.eracent.com/API/v1/MyProducts?$filter=myProduct_ID eq " + prodId;

                HttpEntity<Void> getRequest = new HttpEntity<>(headers);
                ResponseEntity<String> getResponse = restTemplate.exchange(getUrl, HttpMethod.GET, getRequest, String.class);
                System.out.println("GET MyProducts Response for " + prodId + ": " + getResponse.getBody());

                // 5️⃣ Insert API response into portfolio_prodlib_products
                JsonNode prodData = objectMapper.readTree(getResponse.getBody());
                JsonNode productsList = prodData.path("value");
                if (productsList.isArray() && productsList.size() > 0) {
                    for (JsonNode prodNode : productsList) {
                        try {
                            String rawProductName = prodNode.path("rawProductName").asText("");
                            OffsetDateTime createdDate = OffsetDateTime.parse(prodNode.path("createdDate").asText());
                            int processingStatusId = prodNode.path("processingStatus_ID").asInt();
                            String productStatus = (processingStatusId == 2) ? "completed" : "inprogress";
                            int myProduct_ID = prodNode.path("myProduct_ID").asInt();

                            String insertSql = "INSERT INTO portfolio_prodlib_products " +
                                    "(product_name, product_details, product_last_synced_date, product_status, app_id, created_at, updated_at, libproduct_id) " +
                                    "VALUES (?, ?::jsonb, ?, ?, ?, ?, ?, ?)";

                            jdbcTemplate.update(insertSql,
                                    rawProductName,
                                    prodNode.toString(),
                                    createdDate,
                                    productStatus,
                                    2, // app_id
                                    createdDate,
                                    createdDate,
                                    myProduct_ID);
                        } catch (Exception e) {
                            System.err.println("Insert failed for myProduct_ID " + prodNode.path("myProduct_ID").asText() + ": " + e.getMessage());
                        }
                    }
                }
            }

            return response.getBody();

        } catch (HttpClientErrorException e) {
            System.err.println("Status Code: " + e.getStatusCode());
            System.err.println("Response Body: " + e.getResponseBodyAsString());
            throw e;
        } catch (HttpServerErrorException e) {
            System.err.println("Server Error: " + e.getStatusCode());
            System.err.println("Response Body: " + e.getResponseBodyAsString());
            throw e;
        }
    }
}
