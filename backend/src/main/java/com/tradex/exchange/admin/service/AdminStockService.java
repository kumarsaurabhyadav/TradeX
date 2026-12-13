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

import com.tradex.exchange.admin.dto.AdminStockResponse;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminStockService {

    private final StockRepository stockRepository;


    // ==========================================
    // SEARCH AND FILTER STOCKS
    // ==========================================

    public Page<AdminStockResponse> getStocks(

        String search,
        StockStatus status,
        InstrumentSource source,
        int page,
        int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );

        }

        String normalizedSearch = search == null

            ? ""

            : search.trim().toLowerCase(Locale.ROOT);

        if (normalizedSearch.length() > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Search query is too long"
            );

        }

        Pageable pageable = PageRequest.of(

            page,
            size,

            Sort.by(
                Sort.Direction.ASC,
                "symbol",
                "id"
            )

        );

        Specification<Stock> specification =

            (root, query, builder) -> {

                List<Predicate> predicates =
                    new ArrayList<>();

                if (status != null) {

                    predicates.add(

                        builder.equal(
                            root.get("status"),
                            status
                        )

                    );

                }

                if (source != null) {

                    predicates.add(

                        builder.equal(
                            root.get("instrumentSource"),
                            source
                        )

                    );

                }

                if (!normalizedSearch.isEmpty()) {

                    String pattern = "%" +

                        escapeLike(normalizedSearch) +

                        "%";

                    predicates.add(

                        builder.or(

                            builder.like(
                                builder.lower(
                                    root.<String>get("symbol")
                                ),
                                pattern,
                                '\\'
                            ),

                            builder.like(
                                builder.lower(
                                    root.<String>get("companyName")
                                ),
                                pattern,
                                '\\'
                            ),

                            builder.like(
                                builder.lower(
                                    root.<String>get("tradingSymbol")
                                ),
                                pattern,
                                '\\'
                            )

                        )

                    );

                }

                return builder.and(
                    predicates.toArray(new Predicate[0])
                );

            };

        return stockRepository

            .findAll(specification, pageable)

            .map(AdminStockResponse::from);

    }


    // ==========================================
    // GET STOCK DETAILS
    // ==========================================

    public AdminStockResponse getStockById(Long stockId) {

        if (stockId == null || stockId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid stock ID"
            );

        }

        Stock stock = stockRepository.findById(stockId)

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock not found"
                )
            );

        return AdminStockResponse.from(stock);

    }


    // ==========================================
    // ESCAPE SEARCH WILDCARDS
    // ==========================================

    private String escapeLike(String value) {

        return value

            .replace("\\", "\\\\")

            .replace("%", "\\%")

            .replace("_", "\\_");

    }

}