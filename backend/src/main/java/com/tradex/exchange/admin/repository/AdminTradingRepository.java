package com.tradex.exchange.admin.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.model.PaperTrade;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class AdminTradingRepository {

    private final EntityManager entityManager;


    // ==========================================
    // PLATFORM PAPER ORDERS
    // ==========================================

    public Page<PaperOrder> findOrders(

        Long userId,
        Long stockId,
        PaperOrderStatus status,
        PaperOrderSide side,
        PaperOrderType orderType,
        Pageable pageable

    ) {

        CriteriaBuilder builder =
            entityManager.getCriteriaBuilder();

        CriteriaQuery<PaperOrder> query =
            builder.createQuery(PaperOrder.class);

        Root<PaperOrder> root =
            query.from(PaperOrder.class);

        query.select(root);

        query.where(

            buildOrderPredicates(
                builder,
                root,
                userId,
                stockId,
                status,
                side,
                orderType
            )

        );

        query.orderBy(

            builder.desc(root.get("createdAt")),
            builder.desc(root.get("id"))

        );

        List<PaperOrder> orders = entityManager

            .createQuery(query)

            .setFirstResult(
                Math.toIntExact(pageable.getOffset())
            )

            .setMaxResults(pageable.getPageSize())

            .getResultList();


        CriteriaQuery<Long> countQuery =
            builder.createQuery(Long.class);

        Root<PaperOrder> countRoot =
            countQuery.from(PaperOrder.class);

        countQuery.select(builder.count(countRoot));

        countQuery.where(

            buildOrderPredicates(
                builder,
                countRoot,
                userId,
                stockId,
                status,
                side,
                orderType
            )

        );

        long total = entityManager
            .createQuery(countQuery)
            .getSingleResult();

        return new PageImpl<>(
            orders,
            pageable,
            total
        );

    }


    // ==========================================
    // ORDER FILTERS
    // ==========================================

    private Predicate[] buildOrderPredicates(

        CriteriaBuilder builder,
        Root<PaperOrder> root,
        Long userId,
        Long stockId,
        PaperOrderStatus status,
        PaperOrderSide side,
        PaperOrderType orderType

    ) {

        List<Predicate> predicates =
            new ArrayList<>();

        if (userId != null) {

            predicates.add(
                builder.equal(root.get("userId"), userId)
            );

        }

        if (stockId != null) {

            predicates.add(
                builder.equal(root.get("stockId"), stockId)
            );

        }

        if (status != null) {

            predicates.add(
                builder.equal(root.get("status"), status)
            );

        }

        if (side != null) {

            predicates.add(
                builder.equal(root.get("side"), side)
            );

        }

        if (orderType != null) {

            predicates.add(
                builder.equal(
                    root.get("orderType"),
                    orderType
                )
            );

        }

        return predicates.toArray(new Predicate[0]);

    }


    // ==========================================
    // PLATFORM PAPER TRADES
    // ==========================================

    public Page<PaperTrade> findTrades(

        Long userId,
        Long stockId,
        PaperOrderSide side,
        Pageable pageable

    ) {

        CriteriaBuilder builder =
            entityManager.getCriteriaBuilder();

        CriteriaQuery<PaperTrade> query =
            builder.createQuery(PaperTrade.class);

        Root<PaperTrade> root =
            query.from(PaperTrade.class);

        query.select(root);

        query.where(

            buildTradePredicates(
                builder,
                root,
                userId,
                stockId,
                side
            )

        );

        query.orderBy(

            builder.desc(root.get("executedAt")),
            builder.desc(root.get("id"))

        );

        List<PaperTrade> trades = entityManager

            .createQuery(query)

            .setFirstResult(
                Math.toIntExact(pageable.getOffset())
            )

            .setMaxResults(pageable.getPageSize())

            .getResultList();


        CriteriaQuery<Long> countQuery =
            builder.createQuery(Long.class);

        Root<PaperTrade> countRoot =
            countQuery.from(PaperTrade.class);

        countQuery.select(builder.count(countRoot));

        countQuery.where(

            buildTradePredicates(
                builder,
                countRoot,
                userId,
                stockId,
                side
            )

        );

        long total = entityManager
            .createQuery(countQuery)
            .getSingleResult();

        return new PageImpl<>(
            trades,
            pageable,
            total
        );

    }


    // ==========================================
    // TRADE FILTERS
    // ==========================================

    private Predicate[] buildTradePredicates(

        CriteriaBuilder builder,
        Root<PaperTrade> root,
        Long userId,
        Long stockId,
        PaperOrderSide side

    ) {

        List<Predicate> predicates =
            new ArrayList<>();

        if (userId != null) {

            predicates.add(
                builder.equal(root.get("userId"), userId)
            );

        }

        if (stockId != null) {

            predicates.add(
                builder.equal(root.get("stockId"), stockId)
            );

        }

        if (side != null) {

            predicates.add(
                builder.equal(root.get("side"), side)
            );

        }

        return predicates.toArray(new Predicate[0]);

    }


    // ==========================================
    // INDIVIDUAL ORDER
    // ==========================================

    public Optional<PaperOrder> findOrderById(
        Long orderId
    ) {

        return Optional.ofNullable(

            entityManager.find(
                PaperOrder.class,
                orderId
            )

        );

    }


    // ==========================================
    // INDIVIDUAL TRADE
    // ==========================================

    public Optional<PaperTrade> findTradeById(
        Long tradeId
    ) {

        return Optional.ofNullable(

            entityManager.find(
                PaperTrade.class,
                tradeId
            )

        );

    }

}