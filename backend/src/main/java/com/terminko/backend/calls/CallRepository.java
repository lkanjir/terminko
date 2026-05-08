package com.terminko.backend.calls;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CallRepository extends JpaRepository<Call, Long> {
    boolean existsByElevenLabsCallId(String elevenLabsCallId);
}
