package com.workpulse.support.repository;

import com.workpulse.support.entity.SupportTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {

    Page<SupportTicket> findAllByOrganization_IdOrderByUpdatedAtDesc(UUID organizationId, Pageable pageable);

    Page<SupportTicket> findAllByOrderByUpdatedAtDesc(Pageable pageable);

    Optional<SupportTicket> findByIdAndOrganization_Id(UUID id, UUID organizationId);
}
