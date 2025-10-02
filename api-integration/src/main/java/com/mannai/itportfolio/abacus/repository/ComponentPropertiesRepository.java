package com.mannai.itportfolio.abacus.repository;

import com.mannai.itportfolio.abacus.entity.ComponentDetails;
import com.mannai.itportfolio.abacus.entity.ComponentProperties;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ComponentPropertiesRepository extends JpaRepository<ComponentProperties, Integer> {

    // Find ComponentProperties by sourcePropertyKey
    ComponentProperties findBySourcePropertyKey(String sourcePropertyKey);

	ComponentProperties findByComponentAndSourcePropertyKey(ComponentDetails compRef, String identifier);
}
