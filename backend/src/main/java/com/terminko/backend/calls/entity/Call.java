package com.terminko.backend.calls.entity;

import com.terminko.backend.shared.exception.BusinessValidationException;
import com.terminko.backend.shared.exception.ResourceAlreadyExistsException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

import java.time.OffsetDateTime;

@Entity
@Table(name = "calls", schema = "terminko")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Call {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "eleven_labs_conversation_id", nullable = false, unique = true)
    private String elevenLabsConversationId;

    @Column(name = "caller_phone")
    private String callerPhone;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false)
    private CallStatus status;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "ended_at")
    private OffsetDateTime endedAt;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "summary")
    private String summary;

    @Column(name = "outcome")
    private String outcome;

    @Column(name = "webhook_payload_sha256", length = 64)
    private String webhookPayloadSha256;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public Call(String elevenLabsConversationId, String callerPhone) {
        this.elevenLabsConversationId = elevenLabsConversationId;
        this.callerPhone = callerPhone;
        this.status = CallStatus.IN_PROGRESS;
        this.startedAt = OffsetDateTime.now();
    }

    public void complete(
            OffsetDateTime endedAt,
            int durationSeconds,
            String summary,
            String outcome
    ){
        ensureInProgress();
        validateEnd(endedAt);

        this.status = CallStatus.COMPLETED;
        this.endedAt = endedAt;
        this.durationSeconds = durationSeconds;
        this.summary = summary;
        this.outcome = outcome;
    }

    public void finishUnsuccessful(
            CallStatus requestedStatus,
            OffsetDateTime endedAt,
            Integer durationSeconds,
            String summary,
            String outcome
    ) {
        if (requestedStatus != CallStatus.FAILED && requestedStatus != CallStatus.MISSED)
            throw new BusinessValidationException("Only FAILED or MISSED calls can be finished without a transcript");
        ensureInProgress();
        validateEnd(endedAt);
        if (durationSeconds != null && durationSeconds < 0)
            throw new BusinessValidationException("Call duration cannot be negative");

        this.status = requestedStatus;
        this.endedAt = endedAt;
        this.durationSeconds = durationSeconds;
        this.summary = summary;
        this.outcome = outcome;
    }

    private void ensureInProgress() {
        if (status != CallStatus.IN_PROGRESS)
            throw new ResourceAlreadyExistsException("Call is already finished with status " + status);
    }

    private void validateEnd(OffsetDateTime endedAt) {
        if (startedAt.isAfter(endedAt))
            throw new BusinessValidationException("Call cannot start after it ended");
    }

    public void recordWebhookPayloadSha256(String hash) {
        this.webhookPayloadSha256 = hash;
    }
}
