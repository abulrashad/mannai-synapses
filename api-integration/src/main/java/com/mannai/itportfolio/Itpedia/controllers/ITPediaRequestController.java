package com.mannai.itportfolio.Itpedia.controllers;

import com.mannai.itportfolio.Itpedia.processor.ITPediaAuthProcessor;
import com.mannai.itportfolio.Itpedia.service.BulkEntryService;
import com.mannai.itportfolio.Itpedia.service.ProductSyncService;
import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.camel.support.DefaultExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestTemplate;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;



@RestController
@RequestMapping("repo-itpedia")
public class ITPediaRequestController {

    private final BulkEntryService bulkEntryService;
    private final ProductSyncService productSyncService;
    private final ITPediaAuthProcessor authProcessor;
    private final CamelContext camelContext;

	@Value("${itpedia.api.myProductsUrl}")
    private String myProductsUrl;  

    @Autowired
    public ITPediaRequestController(
            BulkEntryService bulkEntryService,
            ProductSyncService productSyncService,
            ITPediaAuthProcessor authProcessor,
            CamelContext camelContext) {
        this.bulkEntryService = bulkEntryService;
        this.productSyncService = productSyncService;
        this.authProcessor = authProcessor;
        this.camelContext = camelContext;
    }

    // Get Authentication Token
    @PostMapping("/getAuth")
    public ResponseEntity<Map<String, Object>> getAuth() throws Exception {
        Exchange exchange = new DefaultExchange(camelContext);
        authProcessor.process(exchange);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = exchange.getMessage().getBody(Map.class);
        return ResponseEntity.ok(response);
    }

    // Bulk Entry API
	@PostMapping("/bulk-entry")
	public ResponseEntity<String> triggerBulkEntry() throws Exception {
		// Get token directly
		String accessToken = authProcessor.getAccessToken(); // returns token string

		if (accessToken == null || accessToken.isEmpty()) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Failed to retrieve access token");
		}

		String response = bulkEntryService.sendBulkEntry(accessToken);
		
		return ResponseEntity.ok(response);
	}


    // Product Sync API (POST): Sync all products or a specific product
	@PostMapping("/products/sync")
	public ResponseEntity<?> syncProducts(@RequestParam(name = "productId", defaultValue = "all") String productId) {
		try {
			// Call existing auth processor method
			String accessToken = authProcessor.getAccessToken(); // returns token string

			if (accessToken == null || accessToken.isEmpty()) {
				return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
						.contentType(MediaType.APPLICATION_JSON)
						.body(Map.of("error", "Failed to retrieve access token"));
			}

			Map<String, Object> result = productSyncService.syncProducts(accessToken, productId);

			return ResponseEntity.ok()
					.contentType(MediaType.APPLICATION_JSON)
					.body(result);

		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.contentType(MediaType.APPLICATION_JSON)
					.body(Map.of("error", e.getMessage()));
		}
	}

// ✅ Get All Products
	@GetMapping("/v1/MyProducts")
public ResponseEntity<String> getMyProducts() {
    try {
        String accessToken = authProcessor.getAccessToken();
        if (accessToken == null || accessToken.isEmpty()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to retrieve access token");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + accessToken);
        headers.set("Accept", "application/json");

        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<String> response = restTemplate.exchange(
                myProductsUrl,  // use injected property
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );

        return ResponseEntity.ok(response.getBody());

    } catch (Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error fetching MyProducts data: " + e.getMessage());
    }
}

// Bulk Sync API (POST): Calls both syncProducts and bulk-entry in sequence
@PostMapping("/bulkSync")
public ResponseEntity<?> bulkSync(
        @RequestParam(name = "productId", defaultValue = "all") String productId) {
    try {
        // get token
        String accessToken = authProcessor.getAccessToken();
        if (accessToken == null || accessToken.isEmpty()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("error", "Failed to retrieve access token"));
        }

        // call product sync
        Map<String, Object> syncResult = productSyncService.syncProducts(accessToken, productId);

        // call bulk entry (returns a JSON string)
        String bulkResponseRaw = bulkEntryService.sendBulkEntry(accessToken);

        // parse bulk response string into a Map (object)
        ObjectMapper mapper = new ObjectMapper();
        Object bulkResponseObj;
        try {
            bulkResponseObj = mapper.readValue(bulkResponseRaw, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            // fallback: if parsing fails, include the raw string
            bulkResponseObj = bulkResponseRaw;
        }

        // compose final response
        Map<String, Object> finalResult = new HashMap<>();
        finalResult.put("productSyncResult", syncResult);
        finalResult.put("bulkEntryResponse", bulkResponseObj);
        finalResult.put("message", "Bulk Sync completed successfully");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(finalResult);

    } catch (Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", e.getMessage()));
    }
}



}

