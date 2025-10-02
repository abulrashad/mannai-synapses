package com.mannai.itportfolio.abacus.controller;

import com.mannai.itportfolio.abacus.service.ComponentDetailsService;
import org.apache.camel.ProducerTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * AbacusController
 *
 * REST endpoints to interact with Abacus API via Camel routes. Uses
 * ProducerTemplate to trigger Camel routes from HTTP requests.
 */
@RestController
@RequestMapping("/abacus")
public class AbacusController {

	private final ProducerTemplate producerTemplate;
	private final ComponentDetailsService service;

	// Inject from application.properties
	@Value("${component.id}")
	private int componentId;

	public AbacusController(ProducerTemplate producerTemplate, ComponentDetailsService service) {
		this.producerTemplate = producerTemplate;
		this.service = service;
	}

	// ===============================
	// Get a specific component by ID
	// ===============================
	@GetMapping("/components/{id}")
	public ResponseEntity<?> getComponentById(@PathVariable int id) {
		// Trigger Camel route "direct:getComponentById" with header "id"
		Object resp = producerTemplate.requestBodyAndHeader("direct:getComponentById", null, "id", id);
		return ResponseEntity.ok(resp);
	}

	// ===============================
	// Fetch all properties for all components
	// ===============================
	@PostMapping("/components/getProperties")
	public ResponseEntity<String> getAllComponentProperties() {
		// Trigger Camel route "direct:getAllProperties"
		// Route returns a String (e.g., JSON or list of components)
		String result = producerTemplate.requestBody("direct:getAllProperties", null, String.class);
		return ResponseEntity.ok(result);
	}

	// ===============================
	// Update properties for a specific component
	// ===============================
	@PatchMapping("/components/{id}/properties")
	public ResponseEntity<?> updateProperties(@PathVariable int id, @RequestBody Object properties) {
		// Map headers to pass component ID to Camel route
		Map<String, Object> headers = Map.of("id", id);

		// Trigger Camel route "direct:updateProperties" with body + headers
		Object resp = producerTemplate.requestBodyAndHeaders("direct:updateProperties", properties, headers);
		return ResponseEntity.ok(resp);
	}

	// ===============================
	// Chained API using property
	// ===============================
//	@GetMapping("/syncAll")
//	public ResponseEntity<?> getComponentWithProperties() {
//
//		// Step 1: Call Camel route to get component
//		Object component = producerTemplate.requestBodyAndHeader("direct:getComponentById", null, "id", componentId);
//
//		// Step 2: Call Camel route to get all properties
//		String properties = producerTemplate.requestBody("direct:getAllProperties", null, String.class);
//
//		// Step 3: Combine results
//		Map<String, Object> response = new HashMap<>();
//		response.put("component", component);
//		response.put("properties", properties);
//
//		return ResponseEntity.ok(response);
//	}

	// ===============================
	// Chained API using property
	// ===============================
	@PostMapping("/syncAll")
	public ResponseEntity<?> getComponentWithProperties() {
	 
	    // Step 1: Call Camel route to get component
	    Object component = producerTemplate.requestBodyAndHeader(
	            "direct:getComponentById", 
	            null, 
	            "id", 
	            componentId
	    );
	 
	    // Step 2: Call Camel route to get all properties
	    String properties = producerTemplate.requestBody(
	            "direct:getAllProperties", 
	            null, 
	            String.class
	    );
	 
	    // Step 3: Combine results
	    Map<String, Object> response = new HashMap<>();
	    response.put("component", component);
	    response.put("properties", properties);
	 
	    return ResponseEntity.ok(response);
	}

}
