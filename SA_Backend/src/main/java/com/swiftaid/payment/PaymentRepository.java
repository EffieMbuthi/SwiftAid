package com.swiftaid.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByCheckoutRequestID(String checkoutRequestID);
    Optional<Payment> findByMerchantRequestID(String merchantRequestID);
    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Payment> findByResponderIdOrderByCreatedAtDesc(Long responderId);
    List<Payment> findByResponderIdAndStatusOrderByCreatedAtDesc(Long responderId, Payment.PaymentStatus status);
}

