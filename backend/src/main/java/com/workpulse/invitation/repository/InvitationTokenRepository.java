package com.workpulse.invitation.repository;

import com.workpulse.invitation.entity.InvitationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvitationTokenRepository extends JpaRepository<InvitationToken, UUID> {
    Optional<InvitationToken> findByToken(String token);

    boolean existsByEmployeeIdAndUsedFalse(UUID employeeId);

    List<InvitationToken> findAllByEmployeeIdAndUsedFalse(UUID employeeId);
}
