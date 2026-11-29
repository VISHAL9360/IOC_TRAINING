package com.srms.repository;

import com.srms.entity.ServiceRequest;
import com.srms.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long>, JpaSpecificationExecutor<ServiceRequest> {

    Optional<ServiceRequest> findByRequestNumber(String requestNumber);

    long countByStatusIn(Collection<RequestStatus> statuses);

    long countByCustomerId(Long customerId);

    long countByCustomerIdAndStatusIn(Long customerId, Collection<RequestStatus> statuses);

    long countByAssignedAgentId(Long agentId);

    long countByAssignedAgentIdAndStatusIn(Long agentId, Collection<RequestStatus> statuses);

    @Query("SELECT COUNT(sr) FROM ServiceRequest sr WHERE sr.slaDeadline < :now AND sr.status NOT IN ('RESOLVED', 'CLOSED', 'ARCHIVED')")
    long countOverdue(@Param("now") LocalDateTime now);

    @Query("SELECT COUNT(sr) FROM ServiceRequest sr WHERE sr.assignedAgent.id = :agentId AND sr.slaDeadline < :now AND sr.status NOT IN ('RESOLVED', 'CLOSED', 'ARCHIVED')")
    long countOverdueForAgent(@Param("agentId") Long agentId, @Param("now") LocalDateTime now);

    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.status NOT IN ('RESOLVED', 'CLOSED', 'ARCHIVED') AND sr.slaDeadline < :now")
    List<ServiceRequest> findOverdueOpenRequests(@Param("now") LocalDateTime now);

    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.status NOT IN ('RESOLVED', 'CLOSED', 'ARCHIVED') AND sr.slaDeadline BETWEEN :now AND :threshold")
    List<ServiceRequest> findApproachingSlaRequests(@Param("now") LocalDateTime now, @Param("threshold") LocalDateTime threshold);

    @Query("SELECT MAX(sr.requestNumber) FROM ServiceRequest sr WHERE sr.requestNumber LIKE CONCAT(:prefix, '%')")
    String findMaxRequestNumberWithPrefix(@Param("prefix") String prefix);

    List<ServiceRequest> findTop10ByOrderByCreatedAtDesc();

    List<ServiceRequest> findTop10ByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<ServiceRequest> findTop10ByAssignedAgentIdOrderBySlaDeadlineAsc(Long agentId);
}
