package com.srms.repository;

import com.srms.entity.SlaPolicy;
import com.srms.enums.Priority;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, Long> {
    Optional<SlaPolicy> findByPriority(Priority priority);
    Optional<SlaPolicy> findByPriorityAndActiveTrue(Priority priority);
}
