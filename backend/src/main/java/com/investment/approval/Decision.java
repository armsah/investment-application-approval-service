package com.investment.approval;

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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"application_id", "approver"}
    )
)
public class Decision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    InvestmentApplication application;

    @Column(nullable = false, length = 100)
    String approver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    DecisionType decisionType;

    @Column(length = 1000)
    String comment;

    @Column(nullable = false)
    Instant createdAt;

    protected Decision() {}

    Decision(InvestmentApplication ia,
             String approver,
             ApiModels.MakeDecision input) {
        this.application = ia;
        this.approver = approver;
        this.decisionType = input.decision();
        this.comment = input.comment();
        this.createdAt = Instant.now();
    }
}