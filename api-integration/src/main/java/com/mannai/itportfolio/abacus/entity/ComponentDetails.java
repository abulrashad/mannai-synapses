package com.mannai.itportfolio.abacus.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vladmihalcea.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.Type;

import java.time.OffsetDateTime;

@Entity
@Table(name = "portfolio_sourceapp_componentdetails")
public class ComponentDetails {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "component_id")
	private Integer componentId;

	@Column(name = "component_name", nullable = false)
	private String componentName;

	@Column(name = "component_source_id", nullable = false)
	private Integer componentSourceId;

	@Type(JsonType.class)
	@Column(name = "component_source_data", columnDefinition = "jsonb")
	private JsonNode componentSourceData;

	@Column(name = "push_status", nullable = false)
	private String pushStatus = "pending";

	@Column(name = "component_modified_name")
	private String componentModifiedName;

	@Column(name = "is_modified")
	private Boolean isModified = false;

	@Column(name = "is_deleted")
	private Boolean isDeleted = false;

	@CreationTimestamp
	@Column(name = "created_at", updatable = false)
	private OffsetDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private OffsetDateTime updatedAt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "app_id", nullable = false)
	private AppDetails app;

	public ComponentDetails() {
	}

	public ComponentDetails(Integer componentId, String componentName, Integer componentSourceId) {
		super();
		this.componentId = componentId;
		this.componentName = componentName;
		this.componentSourceId = componentSourceId;
	}

	public Integer getComponentId() {
		return componentId;
	}

	public void setComponentId(Integer componentId) {
		this.componentId = componentId;
	}

	public String getComponentName() {
		return componentName;
	}

	public void setComponentName(String componentName) {
		this.componentName = componentName;
	}

	public Integer getComponentSourceId() {
		return componentSourceId;
	}

	public void setComponentSourceId(Integer componentSourceId) {
		this.componentSourceId = componentSourceId;
	}

	public JsonNode getComponentSourceData() {
		return componentSourceData;
	}

	public void setComponentSourceData(JsonNode componentSourceData) {
		this.componentSourceData = componentSourceData;
	}

	public String getPushStatus() {
		return pushStatus;
	}

	public void setPushStatus(String pushStatus) {
		this.pushStatus = pushStatus;
	}

	public String getComponentModifiedName() {
		return componentModifiedName;
	}

	public void setComponentModifiedName(String componentModifiedName) {
		this.componentModifiedName = componentModifiedName;
	}

	public Boolean getIsModified() {
		return isModified;
	}

	public void setIsModified(Boolean isModified) {
		this.isModified = isModified;
	}

	public Boolean getIsDeleted() {
		return isDeleted;
	}

	public void setIsDeleted(Boolean isDeleted) {
		this.isDeleted = isDeleted;
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(OffsetDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public OffsetDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(OffsetDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public AppDetails getApp() {
		return app;
	}

	public void setApp(AppDetails app) {
		this.app = app;
	}
}
