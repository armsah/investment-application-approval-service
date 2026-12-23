package com.investment.approval;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Component
public class BusinessMetrics {

    public record SubmittedEvent() {}

    public record DecisionRecordedEvent() {}

    public record ProcessingCompletedEvent(
        Instant createdAt,
        Instant finalizedAt
    ) {}

    private final Counter submitted;
    private final Counter approved;
    private final Counter rejected;
    private final Counter decisions;
    private final Timer processing;

    public BusinessMetrics(MeterRegistry registry) {

        submitted = registry.counter(
            "investment.applications.submitted");

        approved = registry.counter(
            "investment.applications.approved");

        rejected = registry.counter(
            "investment.applications.rejected");

        decisions = registry.counter(
            "investment.decisions.recorded");

        processing = Timer.builder(
                "investment.applications.processing")
            .description("Time from submission to finalization")
            .register(registry);
    }

    @TransactionalEventListener
    public void onSubmitted(SubmittedEvent event) {
        submitted.increment();
    }

    @TransactionalEventListener
    public void onDecisionRecorded(DecisionRecordedEvent event) {
        decisions.increment();
    }

    @TransactionalEventListener
    public void onFinalized(FinalizedEvent event) {

        if (event.status() == Status.APPROVED) {
            approved.increment();
        } else if (event.status() == Status.REJECTED) {
            rejected.increment();
        }
    }

    @TransactionalEventListener
    public void onProcessingCompleted(
            ProcessingCompletedEvent event) {

        Duration duration = Duration.between(
            event.createdAt(),
            event.finalizedAt());

        if (!duration.isNegative()) {
            processing.record(duration);
        }
    }
}