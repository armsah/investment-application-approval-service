package com.investment.approval;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ApiModels {

    private ApiModels() {}

    public record CreateApplication(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @DecimalMin(value = "0.01")
        @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotBlank @Pattern(regexp = "EUR|USD|GBP") String currency,
        @NotNull @Positive Long categoryId,
        @NotNull @Positive Long costCenterId) {}

    public record MakeDecision(
        @NotNull DecisionType decision,
        @Size(max = 1000) String comment) {}

    public record Reference(Long id, String name) {}

    public record Me(String username, List<String> roles) {}

    public record DecisionView(
        Long id,
        String approver,
        DecisionType decision,
        String comment,
        Instant createdAt) {}

    public record ApplicationView(
        Long id,
        String title,
        String description,
        BigDecimal amount,
        String currency,
        String requester,
        Reference category,
        Reference costCenter,
        int requiredApprovers,
        long approvalCount,
        Status status,
        Instant createdAt,
        List<DecisionView> decisions) {}

    public record ApplicationPage(
        List<ApplicationView> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {}
}