package com.swiftaid.emergency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmergencyRepository extends JpaRepository<Emergency, Long> {
    List<Emergency> findByUserId(Long userId);
    List<Emergency> findByAutoCategoryAndStatus(String autoCategory, Emergency.EmergencyStatus status);
}


