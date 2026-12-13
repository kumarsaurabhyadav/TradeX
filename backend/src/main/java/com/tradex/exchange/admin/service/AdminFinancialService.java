package com.tradex.exchange.admin.service;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.admin.dto.AdminFinancialOverviewResponse;
import com.tradex.exchange.admin.repository.AdminStatisticsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminFinancialService {

    private final AdminStatisticsRepository statisticsRepository;


    public AdminFinancialOverviewResponse getOverview() {

        BigDecimal availableBalance =
            statisticsRepository.sumAvailableBalance();

        BigDecimal lockedBalance =
            statisticsRepository.sumLockedBalance();

        BigDecimal totalBalance =
            availableBalance.add(lockedBalance);

        return new AdminFinancialOverviewResponse(

            "INR",

            statisticsRepository.countWallets(),

            availableBalance,

            lockedBalance,

            totalBalance,

            statisticsRepository.countPaperTrades(),

            statisticsRepository.sumPaperTradeValue(),

            Instant.now()

        );

    }

}