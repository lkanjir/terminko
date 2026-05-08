package com.terminko.backend.calls.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

import java.time.OffsetDateTime;

@Entity
@Table(name = "call_messages", schema = "terminko")
@NoArgsConstructor
@Getter
public class CallMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "call_id", nullable = false)
    private Call call;

    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "speaker", nullable = false)
    private CallMessageSpeaker speaker;

    @Column(name = "text_content", nullable = false)
    private String textContent;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public CallMessage(
            Call call,
            Integer sequenceNo,
            CallMessageSpeaker speaker,
            String textContent,
            OffsetDateTime occurredAt
    ){
        this.call = call;
        this.sequenceNo = sequenceNo;
        this.speaker = speaker;
        this.textContent = textContent;
        this.occurredAt = occurredAt;
    }

}
