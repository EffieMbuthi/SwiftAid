package com.swiftaid.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByResponderIdOrderByCreatedAtDesc(Long responderId);
    List<Review> findByEmergencyId(Long emergencyId);
    Optional<Review> findByAssignmentId(Long assignmentId);
    List<Review> findAllByOrderByCreatedAtDesc();
}

