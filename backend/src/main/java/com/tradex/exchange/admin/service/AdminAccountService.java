package com.tradex.exchange.admin.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.AdminUserResponse;
import com.tradex.exchange.admin.dto.UpdateUserStatusRequest;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private final UserRepository userRepository;

    private final AdminIdentityService identityService;

    private final AdminAuditService auditService;


    // ==========================================
    // UPDATE TRADER ACCOUNT STATUS
    // ==========================================

    @Transactional
    public AdminUserResponse updateUserStatus(

        String adminEmail,
        Long userId,
        UpdateUserStatusRequest request

    ) {

        User admin = identityService.requireActiveAdmin(
            adminEmail
        );

        if (userId == null || userId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid user ID"
            );

        }

        if (
            request == null ||
            request.status() == null ||
            request.reason() == null
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Status and reason are required"
            );

        }

        String reason = request.reason().trim();

        if (reason.length() < 5 || reason.length() > 500) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid status update reason"
            );

        }


        // Prevent administrator self-modification.

        if (admin.getId().equals(userId)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Administrators cannot modify their own status"
            );

        }


        // Lock target account.

        User targetUser = userRepository

            .findByIdForUpdate(userId)

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
                )
            );


        // Only trader accounts can be modified.

        if (targetUser.getRole() != UserRole.TRADER) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Administrator accounts cannot be modified"
            );

        }


        UserStatus previousStatus = targetUser.getStatus();

        UserStatus newStatus = request.status();


        // Idempotent status update.

        if (previousStatus == newStatus) {

            return AdminUserResponse.from(targetUser);

        }


        // Update account.

        targetUser.setStatus(newStatus);

        User updatedUser =
            userRepository.saveAndFlush(targetUser);


        // Persist audit record in the same transaction.

        auditService.recordAction(

            admin.getId(),

            "USER_STATUS_UPDATED",

            "USER",

            updatedUser.getId(),

            previousStatus.name(),

            newStatus.name(),

            reason

        );

        return AdminUserResponse.from(updatedUser);

    }

}