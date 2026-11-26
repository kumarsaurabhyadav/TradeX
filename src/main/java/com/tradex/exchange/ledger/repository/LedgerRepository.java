package com.tradex.exchange.ledger.repository;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.model.LedgerEntry;

@Repository
public interface LedgerRepository
        extends JpaRepository<LedgerEntry, Long> {

    Page<LedgerEntry> findByWalletId(
        Long walletId,
        Pageable pageable
    );

    long countByTransactionId(UUID transactionId);

    @Query("""
        SELECT COALESCE(
            SUM(
                CASE
                    WHEN e.entryType =
                        com.tradex.exchange.ledger.model.EntryType.CREDIT
                    THEN e.amount
                    ELSE -e.amount
                END
            ), 0
        )
        FROM LedgerEntry e
        WHERE e.walletId = :walletId
        AND e.accountType = :accountType
    """)
    BigDecimal calculateAccountBalance(
        @Param("walletId") Long walletId,
        @Param("accountType") AccountType accountType
    );
}