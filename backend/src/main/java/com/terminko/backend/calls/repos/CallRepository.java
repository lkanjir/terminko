package com.terminko.backend.calls.repos;

import com.terminko.backend.calls.entity.Call;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CallRepository extends JpaRepository<Call, Long> {
    boolean existsByElevenLabsConversationId(String elevenLabsConversationId);

    Optional<Call> findByElevenLabsConversationId(String elevenLabsConversationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select c
        from Call c
        where c.id = :id
    """)
    Optional<Call> findByIdForUpdate(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select c
        from Call c
        where c.elevenLabsConversationId = :elevenLabsConversationId
    """)
    Optional<Call> findByElevenLabsConversationIdForUpdate(String elevenLabsConversationId);
}
