package com.investment.approval;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class BusinessMetricsTest {

    @Test
    void recordsBusinessMetrics() {

        var registry = new SimpleMeterRegistry();

        try {
            var metrics = new BusinessMetrics(registry);
            Instant now = Instant.now();

            metrics.onSubmitted(
                new BusinessMetrics.SubmittedEvent());

            metrics.onDecisionRecorded(
                new BusinessMetrics.DecisionRecordedEvent());

            metrics.onFinalized(
                new FinalizedEvent(
                    1L, "requester1", Status.APPROVED, now));

            metrics.onFinalized(
                new FinalizedEvent(
                    2L, "requester2", Status.REJECTED, now));

            metrics.onProcessingCompleted(
                new BusinessMetrics.ProcessingCompletedEvent(
                    now.minusSeconds(30), now));

            assertEquals(1.0, registry.get(
                "investment.applications.submitted")
                .counter().count());

            assertEquals(1.0, registry.get(
                "investment.applications.approved")
                .counter().count());

            assertEquals(1.0, registry.get(
                "investment.applications.rejected")
                .counter().count());

            assertEquals(1.0, registry.get(
                "investment.decisions.recorded")
                .counter().count());

            var timer = registry.get(
                "investment.applications.processing").timer();

            assertEquals(1L, timer.count());

            assertEquals(30.0,
                timer.totalTime(TimeUnit.SECONDS), 0.001);

        } finally {
            registry.close();
        }
    }
}