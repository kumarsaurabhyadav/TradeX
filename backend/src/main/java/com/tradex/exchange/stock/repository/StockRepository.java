package com.tradex.exchange.stock.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface StockRepository
    extends JpaRepository<Stock, Long>,
        JpaSpecificationExecutor<Stock> {

    Optional<Stock> findBySymbol(String symbol);

    boolean existsBySymbol(String symbol);

    List<Stock> findByStatus(StockStatus status);

    Optional<Stock> findByExchangeAndSymbolToken(
        String exchange,
        String symbolToken
    );

    List<Stock> findByInstrumentSource(
        InstrumentSource instrumentSource
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM Stock s
        WHERE s.id = :stockId
    """)
    Optional<Stock> findByIdForUpdate(
        @Param("stockId") Long stockId
    );

    @Modifying
    @Query(
        value = """
            INSERT INTO stocks (
                symbol,
                company_name,
                exchange,
                symbol_token,
                trading_symbol,
                instrument_source,
                instrument_synced_at,
                total_volume,
                status,
                created_at,
                updated_at,
                version
            )
            VALUES (
                :symbol,
                :companyName,
                :exchange,
                :symbolToken,
                :tradingSymbol,
                'ANGEL_ONE',
                CURRENT_TIMESTAMP,
                0,
                'ACTIVE',
                CURRENT_TIMESTAMP,
                CURRENT_TIMESTAMP,
                0
            )
            ON CONFLICT DO NOTHING
            """,
        nativeQuery = true
    )
    int insertMarketInstrumentIfAbsent(
        @Param("symbol") String symbol,
        @Param("companyName") String companyName,
        @Param("exchange") String exchange,
        @Param("symbolToken") String symbolToken,
        @Param("tradingSymbol") String tradingSymbol
    );
}