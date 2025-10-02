package com.mannai.itportfolio.abacus.repository;

import com.mannai.itportfolio.abacus.entity.ComponentDetails;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ComponentDetailsRepository extends JpaRepository<ComponentDetails, Integer> {

    // Find component by source ID
    ComponentDetails findByComponentSourceId(int componentSourceId);

    // Find all components with push_status = 'pending'
    List<ComponentDetails> findByPushStatus(String pushStatus);
}
