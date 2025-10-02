package com.mannai.itportfolio.Itpedia.models;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "application.itepedia.authentication")
public class ITPediaAuthConfig {

	private String baseurl;
	private String username;
	private String password;
	private String authendpoint;

	public String getBaseurl() {
		return baseurl;
	}

	public String getAuthendpoint() {
		return authendpoint;
	}

	public void setAuthendpoint(String authendpoint) {
		this.authendpoint = authendpoint;
	}

	public void setBaseurl(String baseurl) {
		this.baseurl = baseurl;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	// Getters and Setters
}