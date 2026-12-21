package com.investment.approval;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

interface ApplicationRepository
        extends JpaRepository<InvestmentApplication, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from InvestmentApplication a where a.id = :id")
    Optional<InvestmentApplication> findForDecision(@Param("id") Long id);

    Page<InvestmentApplication> findByStatus(
            Status status, Pageable pageable);

    Page<InvestmentApplication> findByRequester(
            String requester, Pageable pageable);

    Page<InvestmentApplication> findByRequesterAndStatus(
            String requester, Status status, Pageable pageable);
}