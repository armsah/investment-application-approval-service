package com.investment.approval;

import java.time.Instant;

public record FinalizedEvent(
    Long applicationId,
    String requester,
    Status status,
    Instant occurredAt
) {}