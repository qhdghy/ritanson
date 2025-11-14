package com.ritanson.repository;

import com.ritanson.entity.InviteRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InviteRecordRepository extends JpaRepository<InviteRecord, Long> {
    Optional<InviteRecord> findByInviteCode(String inviteCode);
    List<InviteRecord> findByInviterIdOrderByCreatedAtDesc(Long inviterId);
    List<InviteRecord> findByInviterIdAndStatusOrderByLoggedInAtDesc(Long inviterId, Integer status);
    long countByInviterIdAndStatus(Long inviterId, Integer status);
    Optional<InviteRecord> findByInviteeId(Long inviteeId);
}

