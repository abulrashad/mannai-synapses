package com.mannai.itportfolio.abacus.camel;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.mannai.itportfolio.abacus.camel.TokenBean;
import com.mannai.itportfolio.abacus.service.ComponentDetailsService;
import com.mannai.itportfolio.abacus.service.ComponentPropertiesService;

import java.util.List;
import java.util.Map;

/**
 * AbacusRoute
 *
 * Camel routes for:
 *  - obtaining an OAuth access token from Abacus (/Token)
 *  - fetching Components and Properties from Abacus OData API
 *  - saving a component's child list JSON into DB via ComponentDetailsService
 *
 * Notes:
 *  - Uses dynamic HTTP endpoint: set header "CamelHttpUri" to the real URL,
 *    then send to "http://dummy?httpMethod=...".
 *  - TokenBean caches the token + expiry; /Token is called only if no valid token is present.
 */
@Component
public class AbacusRoute extends RouteBuilder {

    // ===============================
    // Properties injected from application.properties
    // ===============================
    @Value("${abacus.api.base-url}")
    private String baseUrl;          // e.g. https://mannai.avolutionsoftware.com/api

    @Value("${abacus.api.username:}")
    private String username;         // OAuth resource owner username

    @Value("${abacus.api.password:}")
    private String password;         // OAuth resource owner password

    @Value("${abacus.api.filter1}") private String filter1;
    @Value("${abacus.api.filter2}") private String filter2;
    @Value("${abacus.api.filter3}") private String filter3;
    @Value("${abacus.api.filter4}") private String filter4;
    @Value("${abacus.api.filter5}") private String filter5;
    @Value("${abacus.api.filter6}") private String filter6;
    @Value("${abacus.api.filter7}") private String filter7;
    @Value("${abacus.api.filter8}") private String filter8;
    @Value("${abacus.api.filter9}") private String filter9;
    @Value("${abacus.api.filter10}") private String filter10;
    @Value("${abacus.api.filter11}") private String filter11;
    @Value("${abacus.api.filter12}") private String filter12;
    @Value("${abacus.api.filter13}") private String filter13;
    @Value("${abacus.api.filter14}") private String filter14;
    @Value("${abacus.api.filter15}") private String filter15;
    @Value("${abacus.api.filter16}") private String filter16;

    private final TokenBean tokenBean;
    private final ComponentDetailsService service1;
    private final ComponentPropertiesService service2;

    public AbacusRoute(TokenBean tokenBean, ComponentDetailsService service1, ComponentPropertiesService service2) {
        this.tokenBean = tokenBean;
        this.service1 = service1;
        this.service2 = service2;
    }

    @Override
    public void configure() throws Exception {

        // ===============================
        // Route 1: Obtain OAuth Token
        // ===============================
        from("direct:getToken")
            .setHeader("Content-Type", constant("application/x-www-form-urlencoded"))
            .setBody(simple("grant_type=password&username=" + username + "&password=" + password))
            .toD(baseUrl + "/Token?httpMethod=POST")
            .unmarshal().json()
            .process(exchange -> {
                Map<String, Object> response = exchange.getIn().getBody(Map.class);
                if (response == null) {
                    throw new RuntimeException("Empty response when fetching token");
                }

                Object tokenObj = response.get("access_token");
                Object expiresObj = response.get("expires_in");

                if (tokenObj != null && expiresObj != null) {
                    String token = tokenObj.toString();
                    int expiresIn = Integer.parseInt(expiresObj.toString());

                    tokenBean.setAccessToken(token, expiresIn); // Cache token
                    exchange.getMessage().setBody(token);       // Return raw token
                } else {
                    throw new RuntimeException("Token response missing access_token or expires_in: " + response);
                }
            });

        // ===============================
        // Route 2: Get Component by ID and save child components JSON to DB
        // ===============================
        from("direct:getComponentById")
            .routeId("getComponentByIdRoute")
            .process(exchange -> {
                // Ensure valid token
                String token = tokenBean.getAccessToken();
                if (token == null) {
                    token = exchange.getContext()
                                    .createProducerTemplate()
                                    .requestBody("direct:getToken", null, String.class);
                }
                exchange.getIn().setHeader("Authorization", "Bearer " + token);

                // Get component ID from header
                Integer id = exchange.getIn().getHeader("id", Integer.class);
                if (id == null) {
                    throw new IllegalArgumentException("Header 'id' missing");
                }

                // Build API URI for child components
                String filter = "$filter=CreatedBy eq 'Vinesh.Bhatt'";
                exchange.getIn().setHeader("CamelHttpUri", baseUrl + "/Components(" + id + ")/Components?" + filter);
            })
            .to("http://dummy?httpMethod=GET") // Dynamic endpoint
            .log("Raw component response for ID: ${headers.id} -> ${body}")
            .process(exchange -> {
                String json = exchange.getIn().getBody(String.class);
                service1.saveComponents(json);   // Persist raw JSON
            })
            .unmarshal().json()
            .log("Parsed component JSON: ${body}");
        
         

        // ===============================
        // Route 3: Update properties for ALL components in DB
        // ===============================
        from("direct:getAllProperties")
            .routeId("getAllPropertiesRoute")
            .process(exchange -> {
                // 1️⃣ Fetch all component IDs from DB
                List<Map<String, Object>> ids = service2.getAllPendingComponentIds();
                System.out.println("Component IDs in DB: " + ids);

                // 2️⃣ Put list in body for splitting
                exchange.getMessage().setBody(ids);
            })
            // 3️⃣ Split list → process each component
            .split(body()).parallelProcessing(false)
                .process(exchange -> {
                    // 4️⃣ Get / refresh token
                    String token = tokenBean.getAccessToken();
                    if (token == null) {
                        token = exchange.getContext()
                                        .createProducerTemplate()
                                        .requestBody("direct:getToken", null, String.class);
                    }
                    exchange.getMessage().setHeader("Authorization", "Bearer " + token);

                    // 5️⃣ Get current row
                    Map<String, Object> row = exchange.getMessage().getBody(Map.class);
                    Integer componentId = (Integer) row.get("componentId");
                    Integer componentSourceId = (Integer) row.get("componentSourceId");
                    String componentName = (String) row.get("componentName");

                    if (componentSourceId == null) {
                        throw new IllegalArgumentException("componentSourceId is null for row: " + row);
                    }

                    // 6️⃣ Build API URL with dynamic filters
                    String url = baseUrl + "/Components(" + componentSourceId + ")/Properties"
                    	    + "?$filter="
                    	    + "Identifier eq '" + componentSourceId + filter1 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter2 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter3 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter4 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter5 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter6 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter7 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter8 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter9 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter10 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter11 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter12 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter13 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter14 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter15 + "'"
                    	    + " or Identifier eq '" + componentSourceId + filter16 + "'";


                    exchange.getMessage().setHeader("CamelHttpUri", url);
                    exchange.getMessage().setHeader("componentId", componentId);
                    exchange.getMessage().setHeader("componentName", componentName);

                    System.out.println("Processing ComponentId=" + componentId 
                                       + ", SourceId=" + componentSourceId 
                                       + ", Name=" + componentName);
                    System.out.println("API URL: " + url);
                })
                // 7️⃣ Call API
                .to("http://dummy?httpMethod=GET")

                // 8️⃣ Save JSON to DB
                .process(exchange -> {
                    String json = exchange.getMessage().getBody(String.class);
                    Integer componentId = exchange.getMessage().getHeader("componentId", Integer.class);
                    String componentName = exchange.getMessage().getHeader("componentName", String.class);

                    service2.saveComponentsProperties(json, componentId );
                    System.out.println("✅ Saved JSON for ComponentId=" + componentId  );
                })
            .end()
            // 9️⃣ Return the original list of components
            .process(exchange -> {
                List<Map<String, Object>> ids = service2.getAllPendingComponentIds();
                exchange.getMessage().setBody(ids);
            });
    }
}
