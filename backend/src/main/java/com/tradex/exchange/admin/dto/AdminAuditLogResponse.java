package com.tradex.exchange.admin.dto;

import java.time.Instant;

import com.tradex.exchange.admin.model.AdminAuditLog;

public record AdminAuditLogResponse(

    Long id,
    Long adminUserId,
    String action,
    String targetType,
    Long targetId,
    String previousValue,
    String newValue,
    String reason,
    Instant createdAt

) {

    public static AdminAuditLogResponse from(
        AdminAuditLog log
    ) {

        return new AdminAuditLogResponse(

            log.getId(),
            log.getAdminUserId(),
            log.getAction(),
            log.getTargetType(),
            log.getTargetId(),
            log.getPreviousValue(),
            log.getNewValue(),
            log.getReason(),
            log.getCreatedAt()

        );

    }

}