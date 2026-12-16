package com.labourproject.project.repositories;

import com.labourproject.project.entity.Quote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuoteRepository extends JpaRepository<Quote, Integer> {

    List<Quote> findByJobRequestId(int jobRequestId);

    Optional<Quote> findByJobRequestIdAndStatus(
            int jobRequestId,
            String status
    );

    List<Quote> findByJobRequestIdInAndStatus(
            Collection<Integer> jobRequestIds,
            String status
    );

    Optional<Quote> findByJobRequestIdAndWorkerId(int jobRequestId, int workerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Quote q WHERE q.id = :quoteId")
    Optional<Quote> findByIdForUpdate(@Param("quoteId") int quoteId);

    List<Quote> findByWorkerId(int workerId);
}