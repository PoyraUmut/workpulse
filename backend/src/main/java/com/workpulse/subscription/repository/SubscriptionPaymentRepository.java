package com.workpulse.subscription.repository;

import com.workpulse.subscription.entity.SubscriptionPayment;
import com.workpulse.subscription.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionPaymentRepository extends JpaRepository<SubscriptionPayment, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from SubscriptionPayment payment where payment.id = :paymentId")
    Optional<SubscriptionPayment> findByIdForUpdate(@Param("paymentId") UUID paymentId);

    List<SubscriptionPayment> findAllByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);

    List<SubscriptionPayment> findAllByStatusOrderByCreatedAtAsc(PaymentStatus status);

    boolean existsByOrganization_IdAndStatus(UUID organizationId, PaymentStatus status);
}
