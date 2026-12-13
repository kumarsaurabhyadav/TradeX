package com.tradex.exchange.admin.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.AdminAuditLogResponse;
import com.tradex.exchange.admin.model.AdminAuditLog;
import com.tradex.exchange.admin.repository.AdminAuditLogRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAuditService {

    private final AdminAuditLogRepository auditRepository;


    // ==========================================
    // RECORD ADMINISTRATIVE ACTION
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAction(

        Long adminUserId,
        String action,
        String targetType,
        Long targetId,
        String previousValue,
        String newValue,
        String reason

    ) {

        AdminAuditLog auditLog = new AdminAuditLog(

            adminUserId,
            action,
            targetType,
            targetId,
            previousValue,
            newValue,
            reason

        );

        auditRepository.save(auditLog);

    }


    // ==========================================
    // GET AUDIT HISTORY
    // ==========================================

    public Page<AdminAuditLogResponse> getAuditLogs(

        Long adminUserId,
        String targetType,
        Long targetId,
        int page,
        int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );

        }

        if (adminUserId != null && adminUserId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid admin user ID"
            );

        }

        if (targetId != null && targetId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid target ID"
            );

        }

        if ((targetType == null) != (targetId == null)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Target type and target ID must be provided together"
            );

        }

        if (adminUserId != null && targetType != null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Use either admin filter or target filter"
            );

        }

        Pageable pageable = PageRequest.of(

            page,
            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )

        );

        Page<AdminAuditLog> result;

        if (adminUserId != null) {

            result = auditRepository.findByAdminUserId(
                adminUserId,
                pageable
            );

        } else if (targetType != null) {

            result =
                auditRepository.findByTargetTypeAndTargetId(
                    targetType,
                    targetId,
                    pageable
                );

        } else {

            result = auditRepository.findAll(pageable);

        }

        return result.map(AdminAuditLogResponse::from);

    }

}