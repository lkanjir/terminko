package com.terminko.backend.calls.repos;

import com.terminko.backend.calls.entity.CallMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CallMessageRepository extends JpaRepository<CallMessage, Long> {
    @Query("""
            select coalesce(max(cm.sequenceNo), 0) from CallMessage cm
                    where cm.call.id = :callId
        """)
    int findMaxSequenceNo(Long callId);

    List<CallMessage> findByCallIdOrderBySequenceNo(Long callId);

    boolean existsByCallIdAndSequenceNo(Long callId, Integer sequenceNo);
}
