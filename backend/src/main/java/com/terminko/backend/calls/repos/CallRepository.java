package com.terminko.backend.calls.repos;

import com.terminko.backend.calls.entity.Call;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CallRepository extends JpaRepository<Call, Long> {
    boolean existsByElevenLabsConversationId(String elevenLabsConversationId);
}
