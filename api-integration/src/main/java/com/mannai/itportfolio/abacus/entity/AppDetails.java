package com.mannai.itportfolio.abacus.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "portfolio_app_details")
public class AppDetails {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "app_id")
	private Integer appId;

	@Column(name = "app_name")
	private String appName;

	public AppDetails() {
	}

	public Integer getAppId() {
		return appId;
	}

	public void setAppId(Integer appId) {
		this.appId = appId;
	}

	public String getAppName() {
		return appName;
	}

	public void setAppName(String appName) {
		this.appName = appName;
	}
}
