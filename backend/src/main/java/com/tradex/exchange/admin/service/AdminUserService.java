package com.tradex.exchange.admin.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.AdminUserResponse;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final int MAX_SEARCH_LENGTH = 100;

    private final UserRepository userRepository;


    // ==========================================
    // SEARCH AND FILTER USERS
    // ==========================================

    public Page<AdminUserResponse> getUsers(

        String search,

        UserRole role,

        UserStatus status,

        int page,

        int size

    ) {

        validatePagination(page, size);

        String normalizedSearch = normalizeSearch(search);


        Pageable pageable = PageRequest.of(

            page,

            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )

        );


        Specification<User> specification =

            (root, query, criteriaBuilder) -> {

                List<Predicate> predicates =
                    new ArrayList<>();


                // Filter by user role.

                if (role != null) {

                    predicates.add(

                        criteriaBuilder.equal(
                            root.get("role"),
                            role
                        )

                    );

                }


                // Filter by account status.

                if (status != null) {

                    predicates.add(

                        criteriaBuilder.equal(
                            root.get("status"),
                            status
                        )

                    );

                }


                // Search by name or email.

                if (!normalizedSearch.isEmpty()) {

                    String pattern = "%" +

                        escapeLikePattern(normalizedSearch) +

                        "%";


                    Predicate nameMatches =

                        criteriaBuilder.like(

                            criteriaBuilder.lower(
                                root.<String>get("fullName")
                            ),

                            pattern,

                            '\\'

                        );


                    Predicate emailMatches =

                        criteriaBuilder.like(

                            criteriaBuilder.lower(
                                root.<String>get("email")
                            ),

                            pattern,

                            '\\'

                        );


                    predicates.add(

                        criteriaBuilder.or(
                            nameMatches,
                            emailMatches
                        )

                    );

                }


                return criteriaBuilder.and(

                    predicates.toArray(
                        new Predicate[0]
                    )

                );

            };


        return userRepository

            .findAll(specification, pageable)

            .map(AdminUserResponse::from);

    }


    // ==========================================
    // GET INDIVIDUAL USER DETAILS
    // ==========================================

    public AdminUserResponse getUserById(Long userId) {

        if (userId == null || userId <= 0) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid user ID"

            );

        }


        User user = userRepository.findById(userId)

            .orElseThrow(() ->

                new ResponseStatusException(

                    HttpStatus.NOT_FOUND,

                    "User not found"

                )

            );


        return AdminUserResponse.from(user);

    }


    // ==========================================
    // VALIDATE PAGINATION
    // ==========================================

    private void validatePagination(

        int page,

        int size

    ) {

        if (

            page < 0 ||

            size < 1 ||

            size > MAX_PAGE_SIZE

        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid pagination parameters"

            );

        }

    }


    // ==========================================
    // NORMALIZE SEARCH
    // ==========================================

    private String normalizeSearch(String search) {

        if (search == null) {

            return "";

        }


        String normalized = search

            .trim()

            .toLowerCase(Locale.ROOT);


        if (normalized.length() > MAX_SEARCH_LENGTH) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Search query is too long"

            );

        }


        return normalized;

    }


    // ==========================================
    // ESCAPE SQL LIKE WILDCARDS
    // ==========================================

    private String escapeLikePattern(String value) {

        return value

            .replace("\\", "\\\\")

            .replace("%", "\\%")

            .replace("_", "\\_");

    }

}