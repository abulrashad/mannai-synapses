package com.mannai.itportfolio.Itpedia.routes;

import java.util.List;
import java.util.Map;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class ITPediaPostAPIRoute extends RouteBuilder {

	@Override
	public void configure() {

		// Route for Bulk Entry POST API
		from("direct:callBulkEntryApi")
				.routeId("itpedia-bulk-entry-db-route")
				.setBody(constant(
						"SELECT source_property_value FROM component.properties WHERE source_property_key = 'product_info'"))
				.to("jdbc:dataSource")

				.process(exchange -> {
					List<Map<String, Object>> rows = exchange.getIn().getBody(List.class);
					if (rows != null && !rows.isEmpty()) {
						List<String> cleanedJsonList = rows.stream().map(row -> {
							String json = (String) row.get("source_property_value");
							if (json.startsWith("\"") && json.endsWith("\"")) {
								json = json.substring(1, json.length() - 1).replace("\\\"", "\"");
							}
							return json;
						}).toList();

						// Join them as comma-separated
						String wrappedJson = "[" + String.join(",", cleanedJsonList) + "]";
						exchange.getIn().setBody(wrappedJson);

					}
				})

				.removeHeaders("*")
				.setHeader("CamelHttpMethod", constant("POST"))
				.setHeader("Content-Type", constant("application/json"))
				// 🔑 Add authorization token dynamically from your auth processor or context
				.setHeader("Authorization", simple("Bearer ${header.access_token}"))
				.to("https://itpedia.eracent.com/API/v1/MyProductsBulkEntry?bridgeEndpoint=true&throwExceptionOnFailure=false")
				.log(">>> Bulk Entry API Response: ${body}");

	
	}
}
