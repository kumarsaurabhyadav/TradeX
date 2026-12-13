package com.tradex.exchange.admin.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import com.tradex.exchange.admin.model.AdminAuditLog;

public interface AdminAuditLogRepository
    extends Repository<AdminAuditLog, Long> {

    AdminAuditLog save(AdminAuditLog auditLog);

    Page<AdminAuditLog> findAll(Pageable pageable);

    Page<AdminAuditLog> findByAdminUserId(
        Long adminUserId,
        Pageable pageable
    );

    Page<AdminAuditLog> findByTargetTypeAndTargetId(
        String targetType,
        Long targetId,
        Pageable pageable
    );

}