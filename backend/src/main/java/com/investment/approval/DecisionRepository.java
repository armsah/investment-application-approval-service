package com.investment.approval;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface DecisionRepository extends JpaRepository<Decision, Long> {

    boolean existsByApplicationIdAndApprover(
            Long applicationId, String approver);

    long countByApplicationIdAndDecisionType(
            Long applicationId, DecisionType decisionType);

    List<Decision> findByApplicationIdOrderByCreatedAtAscIdAsc(
            Long applicationId);
}