package com.swiftaid.emergency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmergencyAssignmentRepository extends JpaRepository<EmergencyAssignment, Long> {
    Optional<EmergencyAssignment> findByEmergencyId(Long emergencyId);
    List<EmergencyAssignment> findByResponderId(Long responderId);
    List<EmergencyAssignment> findByResponderIdAndAcceptedAtBetween(Long responderId, LocalDateTime start, LocalDateTime end);
    List<EmergencyAssignment> findByResponderIdAndPaymentStatus(Long responderId, String paymentStatus);
    
    @Query("SELECT COUNT(ea) FROM EmergencyAssignment ea WHERE ea.responderId = :responderId AND DATE(ea.acceptedAt) = :date")
    Long countByResponderIdAndDate(Long responderId, LocalDate date);
    
    @Query("SELECT ea FROM EmergencyAssignment ea WHERE ea.responderId = :responderId AND ea.jobStatus = :status")
    List<EmergencyAssignment> findByResponderIdAndJobStatus(Long responderId, EmergencyAssignment.JobStatus status);
}

