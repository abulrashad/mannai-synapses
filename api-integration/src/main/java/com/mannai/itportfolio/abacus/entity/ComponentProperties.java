package com.mannai.itportfolio.abacus.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import org.hibernate.annotations.Type;
import com.fasterxml.jackson.databind.JsonNode;
import com.vladmihalcea.hibernate.type.json.JsonBinaryType;
import com.vladmihalcea.hibernate.type.json.JsonType;

@Entity
@Table(name = "portfolio_sourceapp_componentproperties")
 public class ComponentProperties {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer componentPropertyId;

    @Column(name = "source_property_key", nullable = false)
    private String sourcePropertyKey;

    @Type(JsonType.class)
    @Column(name = "source_property_value", columnDefinition = "jsonb")
    private JsonNode sourcePropertyValue;

    @Type(JsonType.class)
    @Column(name = "modified_property_value", columnDefinition = "jsonb")
    private JsonNode modifiedPropertyValue;

    // Proper relationship to ComponentDetails
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "component_id", nullable = false)
    private ComponentDetails component;

    @Column(name = "is_deleted")
    private Boolean isDeleted = false;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    // ---------------- GETTERS / SETTERS ----------------

    public Integer getComponentPropertyId() {
        return componentPropertyId;
    }

    public void setComponentPropertyId(Integer componentPropertyId) {
        this.componentPropertyId = componentPropertyId;
    }

    public String getSourcePropertyKey() {
        return sourcePropertyKey;
    }

    public void setSourcePropertyKey(String sourcePropertyKey) {
        this.sourcePropertyKey = sourcePropertyKey;
    }

    public JsonNode getSourcePropertyValue() {
        return sourcePropertyValue;
    }

    public void setSourcePropertyValue(JsonNode sourcePropertyValue) {
        this.sourcePropertyValue = sourcePropertyValue;
    }

    public JsonNode getModifiedPropertyValue() {
        return modifiedPropertyValue;
    }

    public void setModifiedPropertyValue(JsonNode modifiedPropertyValue) {
        this.modifiedPropertyValue = modifiedPropertyValue;
    }

    public ComponentDetails getComponent() {
        return component;
    }

    public void setComponent(ComponentDetails component) {
        this.component = component;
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
}
