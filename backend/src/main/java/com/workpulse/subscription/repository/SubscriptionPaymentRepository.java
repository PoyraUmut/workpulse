package com.workpulse.subscription.repository;

import com.workpulse.subscription.entity.SubscriptionPayment;
import com.workpulse.subscription.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SubscriptionPaymentRepository extends JpaRepository<SubscriptionPayment, UUID> {

    List<SubscriptionPayment> findAllByOrganization_IdOrderByCreatedAtDesc(UUID organizationId);

    List<SubscriptionPayment> findAllByStatusOrderByCreatedAtAsc(PaymentStatus status);

    boolean existsByOrganization_IdAndStatus(UUID organizationId, PaymentStatus status);
}
