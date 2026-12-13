package com.tradex.exchange.admin.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "admin_audit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "admin_user_id",
        nullable = false,
        updatable = false
    )
    private Long adminUserId;

    @Column(
        nullable = false,
        length = 50,
        updatable = false
    )
    private String action;

    @Column(
        name = "target_type",
        nullable = false,
        length = 30,
        updatable = false
    )
    private String targetType;

    @Column(
        name = "target_id",
        nullable = false,
        updatable = false
    )
    private Long targetId;

    @Column(
        name = "previous_value",
        length = 255,
        updatable = false
    )
    private String previousValue;

    @Column(
        name = "new_value",
        length = 255,
        updatable = false
    )
    private String newValue;

    @Column(
        nullable = false,
        length = 500,
        updatable = false
    )
    private String reason;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    public AdminAuditLog(

        Long adminUserId,
        String action,
        String targetType,
        Long targetId,
        String previousValue,
        String newValue,
        String reason

    ) {

        this.adminUserId = adminUserId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.reason = reason;
        this.createdAt = Instant.now();

    }

}