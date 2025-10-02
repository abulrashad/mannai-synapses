package com.mannai.itportfolio.abacus.service;

import com.mannai.itportfolio.abacus.entity.AppDetails;
import com.mannai.itportfolio.abacus.entity.ComponentDetails;
import com.mannai.itportfolio.abacus.repository.ComponentDetailsRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class ComponentDetailsService {

    private final ComponentDetailsRepository repository;
    private final ObjectMapper objectMapper;
    private final EntityManager em;
    private final int app_Id = 1; // Hardcoded

    public ComponentDetailsService(ComponentDetailsRepository repository, ObjectMapper objectMapper, EntityManager em) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.em = em;
    }

    @Transactional
    public void saveComponents(String jsonResponse) throws Exception {
        AppDetails appRef = em.getReference(AppDetails.class, app_Id);
        JsonNode root = objectMapper.readTree(jsonResponse);
        JsonNode values = root.get("value");

        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                int sourceId = node.path("EEID").asInt();

                // Check if component exists
                ComponentDetails comp = repository.findByComponentSourceId(sourceId);

                if (comp == null) {
                    // Component not found -> create new
                    comp = new ComponentDetails();
                    comp.setComponentSourceId(sourceId);
                    comp.setApp(appRef);
                    
                    // Update fields for new component
                    updateComponent(comp, node, appRef);
                    System.out.println("Inserted new component: " + comp.getComponentName() + " (EEID: " + comp.getComponentSourceId() + ")");
                } else {
                    // Component exists -> update using separate method
//                    updateComponent(comp, node, appRef);
//                    System.out.println("Updated existing component: " + comp.getComponentName() + " (EEID: " + comp.getComponentSourceId() + ")");
                }

                // Save new or updated component
                repository.save(comp);
            }
        } else {
            System.out.println("No 'value' array found in JSON.");
        }
    }

    // Separate method to update component fields
    private void updateComponent(ComponentDetails comp, JsonNode node, AppDetails appRef) {
        comp.setComponentName(node.path("Name").asText(null));
        comp.setComponentSourceId(node.path("EEID").asInt());
        comp.setComponentSourceData(node); // store full JSON
        comp.setApp(appRef);
        System.out.println("updateComponent() method executed for: " + node.path("Name").asText(null));
    }
}
