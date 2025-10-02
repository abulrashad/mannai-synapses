package com.mannai.itportfolio.Itpedia.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class ITPediaAuthProcessor implements Processor {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String authUrl = "https://itpedia.eracent.com/API/token";
    private final String username = "rashad.abulaala";
    private final String password = "Hyd@1234!@#$";

    private String token;
    private long expiryTime = 0L;

   
    @Override
	public void process(Exchange exchange) throws Exception {
		String accessToken = getAccessToken();
		exchange.getIn().setHeader("Authorization", "Bearer " + accessToken);

		// Set the body to a JSON-like Map structure containing the token
		Map<String, Object> body = Map.of(
			"access_token", accessToken,
			"token_type", "Bearer",
			"expires_in", 55 * 60 // seconds
		);
		exchange.getIn().setBody(body);
	}


    public synchronized String getAccessToken() {
        if (token == null || System.currentTimeMillis() >= expiryTime) {
            fetchNewToken();
        }
        return token;
    }

    private void fetchNewToken() {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            String body = "username=" + username + "&password=" + password;

            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    authUrl,
                    HttpMethod.POST,
                    entity,
                    Map.class
            );

            Map<String, Object> respBody = response.getBody();
            if (respBody == null || !respBody.containsKey("access_token")) {
                throw new RuntimeException("Invalid token response: " + respBody);
            }

            token = (String) respBody.get("access_token");
            expiryTime = System.currentTimeMillis() + 55 * 60 * 1000; // cache 55 minutes

            System.out.println(">>> Fetched new access token: " + token);

        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch token", e);
        }
    }
}