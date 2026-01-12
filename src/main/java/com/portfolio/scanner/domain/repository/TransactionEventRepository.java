package com.portfolio.scanner.domain.repository;

import com.portfolio.scanner.domain.entity.TransactionEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionEventRepository extends JpaRepository<TransactionEvent, Long> {

    Optional<TransactionEvent> findByEventId(UUID eventId);

    List<TransactionEvent> findByPublishedFalseOrderByCreatedAtAsc();

    @Query("SELECT e FROM TransactionEvent e WHERE e.published = false ORDER BY e.createdAt ASC")
    Page<TransactionEvent> findUnpublishedEvents(Pageable pageable);

    @Query("SELECT COUNT(e) FROM TransactionEvent e WHERE e.published = false")
    long countUnpublishedEvents();

    @Query("SELECT e FROM TransactionEvent e WHERE e.eventType = :eventType AND e.createdAt >= :since")
    List<TransactionEvent> findByEventTypeAndCreatedAtAfter(
            @Param("eventType") String eventType,
            @Param("since") Instant since
    );

    @Modifying
    @Query("UPDATE TransactionEvent e SET e.published = true, e.publishedAt = :publishedAt WHERE e.id IN :ids")
    int markAsPublished(@Param("ids") List<Long> ids, @Param("publishedAt") Instant publishedAt);

    @Modifying
    @Query("DELETE FROM TransactionEvent e WHERE e.published = true AND e.publishedAt < :before")
    int deleteOldPublishedEvents(@Param("before") Instant before);
}
