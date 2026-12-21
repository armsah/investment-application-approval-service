package com.investment.approval;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class InvestmentApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 150)
    String title;

    @Column(nullable = false, length = 2000)
    String description;

    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal amount;

    @Column(nullable = false, length = 3)
    String currency;

    @Column(nullable = false, length = 100)
    String requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cost_center_id", nullable = false)
    CostCenter costCenter;

    @Column(nullable = false)
    int requiredApprovers;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    Status status;

    @Column(nullable = false)
    Instant createdAt;

    protected InvestmentApplication() {}

    InvestmentApplication(ApiModels.CreateApplication input,
                          CostCenter center,
                          String requester) {
        this.title = input.title().strip();
        this.description = input.description().strip();
        this.amount = input.amount();
        this.currency = input.currency();
        this.requester = requester;
        this.costCenter = center;
        this.requiredApprovers =
            ApprovalPolicy.requiredApprovers(input.amount());
        this.status = Status.PENDING;
        this.createdAt = Instant.now();
    }

    void apply(DecisionType decision, long approvals) {
        if (status != Status.PENDING)
            throw ApiErrors.conflict("Application is already finalized");

        if (decision == DecisionType.REJECT)
            status = Status.REJECTED;
        else if (approvals >= requiredApprovers)
            status = Status.APPROVED;
    }
}