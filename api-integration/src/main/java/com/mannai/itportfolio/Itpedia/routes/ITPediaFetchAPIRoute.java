package com.mannai.itportfolio.Itpedia.routes;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mannai.itportfolio.Itpedia.processor.ITPediaAuthProcessor;

@Component
public class ITPediaFetchAPIRoute extends RouteBuilder {

	@Autowired
	private ITPediaAuthProcessor authProcessor;

	@Override
	public void configure() throws Exception {
		// TODO Auto-generated method stub
		from("direct:getItPediaAuth").process(authProcessor).marshal().json();
		

	}

//	@Override
//    public void configure() throws Exception {
//
//        from("direct:getItPediaAuth")
//            .routeId("get-itpedia-token-route")
//            .log("Received authentication request: ${body}")
//
//            // Transform Map<String, Object> into URL-encoded string
//            .process(exchange -> {
//                @SuppressWarnings("unchecked")
//                Map<String, Object> body = exchange.getIn().getBody(Map.class);
//                String username = "rashad.abulaala";
//                String password = "Hyd@1234!@#$";
//
//                String formBody = "username=" + username + "&password=" + password;
//                exchange.getIn().setBody(formBody);
//            })
//
//            // Set required headers
//            .setHeader(Exchange.HTTP_METHOD, constant("POST"))
//            .setHeader(Exchange.CONTENT_TYPE, constant("application/x-www-form-urlencoded"))
//
//            // Replace with your actual endpoint
//            .toD("https://itpedia.eracent.com/API/token")
//
//            .log("Response received from ITPedia: ${body}")
//            .convertBodyTo(String.class);  // convert InputStream to String
//    }


}
