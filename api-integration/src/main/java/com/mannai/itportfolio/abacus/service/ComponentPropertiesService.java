package com.mannai.itportfolio.abacus.service;

import com.mannai.itportfolio.abacus.entity.ComponentProperties;
import com.mannai.itportfolio.abacus.entity.ComponentDetails;
import com.mannai.itportfolio.abacus.repository.ComponentDetailsRepository;
import com.mannai.itportfolio.abacus.repository.ComponentPropertiesRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ComponentPropertiesService {

    private final ComponentPropertiesRepository repository;
    private final ComponentDetailsRepository componentDetailsRepository;
    private final ObjectMapper objectMapper;
    private final EntityManager em;

    public ComponentPropertiesService(
            ComponentPropertiesRepository repository,
            ComponentDetailsRepository componentDetailsRepository,
            ObjectMapper objectMapper,
            EntityManager em) {
        this.repository = repository;
        this.componentDetailsRepository = componentDetailsRepository;
        this.objectMapper = objectMapper;
        this.em = em;
    }

    @Transactional
    public void saveComponentsProperties(String jsonResponse, int componentId) throws Exception {
        // Get reference to ComponentDetails (foreign key)
        ComponentDetails compRef = em.getReference(ComponentDetails.class, componentId);

        // Parse JSON
        JsonNode rootNode = objectMapper.readTree(jsonResponse);
        JsonNode valueArray = rootNode.get("value"); // get the "value" array

        if (valueArray != null && valueArray.isArray()) {
            for (JsonNode propNode : valueArray) {
                // Extract Identifier as sourcePropertyKey
                String identifier = propNode.get("Identifier").asText();

                // Check if a property with this key already exists for this component
                ComponentProperties existing = repository.findByComponentAndSourcePropertyKey(compRef, identifier);

                if (existing == null) {
                    // Insert new record only
                    ComponentProperties compProp = new ComponentProperties();
                    compProp.setSourcePropertyKey(identifier);
                    compProp.setComponent(compRef);
                    compProp.setSourcePropertyValue(propNode); // store JSON
                    repository.save(compProp);

                    System.out.println("Inserted new ComponentProperties for key=" + identifier);
                } else {
                    System.out.println("Skipped existing ComponentProperties for key=" + identifier);
                }
            }
        } else {
            System.out.println("No 'value' array found in JSON.");
        }
    }

 // Fetch all component IDs where push_status = 'pending'
    public List<Map<String, Object>> getAllPendingComponentIds() {
        return componentDetailsRepository.findByPushStatus("pending")
                .stream()
                .map(cd -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("componentId", cd.getComponentId());
                    map.put("componentSourceId", cd.getComponentSourceId());
                    map.put("componentName", cd.getComponentName());
                    return map;
                })
                .collect(Collectors.toList());
    }

}
