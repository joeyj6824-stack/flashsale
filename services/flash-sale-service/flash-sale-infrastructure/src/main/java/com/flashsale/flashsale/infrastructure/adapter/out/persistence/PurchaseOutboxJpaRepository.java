package com.flashsale.flashsale.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PurchaseOutboxJpaRepository extends JpaRepository<PurchaseOutboxJpaEntity, UUID> {

    List<PurchaseOutboxJpaEntity> findTop50ByStatusOrderByCreatedAtAsc(String status);

    @Modifying
    @Query("""
            UPDATE PurchaseOutboxJpaEntity o
            SET o.status = :publishedStatus, o.publishedAt = :publishedAt
            WHERE o.purchaseId = :purchaseId AND o.status = :pendingStatus
            """)
    int markPublishedIfPending(
            @Param("purchaseId") UUID purchaseId,
            @Param("pendingStatus") String pendingStatus,
            @Param("publishedStatus") String publishedStatus,
            @Param("publishedAt") Instant publishedAt);

    @Modifying
    @Query("""
            UPDATE PurchaseOutboxJpaEntity o
            SET o.status = :status, o.completedAt = :completedAt
            WHERE o.purchaseId = :purchaseId
            """)
    int updateStatus(
            @Param("purchaseId") UUID purchaseId,
            @Param("status") String status,
            @Param("completedAt") Instant completedAt);

    @Modifying
    @Query("""
            UPDATE PurchaseOutboxJpaEntity o
            SET o.status = :failedStatus, o.completedAt = :completedAt
            WHERE o.purchaseId = :purchaseId AND o.status = :publishedStatus
            """)
    int markFailedIfPublished(
            @Param("purchaseId") UUID purchaseId,
            @Param("publishedStatus") String publishedStatus,
            @Param("failedStatus") String failedStatus,
            @Param("completedAt") Instant completedAt);

    @Modifying
    @Query("""
            UPDATE PurchaseOutboxJpaEntity o
            SET o.status = :pendingStatus, o.publishedAt = NULL
            WHERE o.purchaseId = :purchaseId AND o.status = :publishedStatus
            """)
    int revertToPending(
            @Param("purchaseId") UUID purchaseId,
            @Param("publishedStatus") String publishedStatus,
            @Param("pendingStatus") String pendingStatus);
}
