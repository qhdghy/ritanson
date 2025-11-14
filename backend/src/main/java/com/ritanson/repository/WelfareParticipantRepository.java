package com.ritanson.repository;

import com.ritanson.entity.WelfareParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WelfareParticipantRepository extends JpaRepository<WelfareParticipant, Long> {
    Optional<WelfareParticipant> findByActivityIdAndUserId(Long activityId, Long userId);
    List<WelfareParticipant> findByActivityIdOrderByParticipatedAtDesc(Long activityId);
    List<WelfareParticipant> findByActivityIdAndStatusOrderByWonAtDesc(Long activityId, Integer status);
    long countByActivityId(Long activityId);
}

