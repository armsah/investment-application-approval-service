package com.investment.approval;

import java.time.Instant;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.investment.approval.ApiModels.ApplicationPage;
import com.investment.approval.ApiModels.ApplicationView;
import com.investment.approval.ApiModels.CreateApplication;
import com.investment.approval.ApiModels.DecisionView;
import com.investment.approval.ApiModels.MakeDecision;
import com.investment.approval.ApiModels.Reference;

@Service
public class ApplicationService {

    private final ApplicationRepository applications;
    private final DecisionRepository decisions;
    private final CostCenterRepository centers;
    private final ApplicationEventPublisher events;

    public ApplicationService(
            ApplicationRepository applications,
            DecisionRepository decisions,
            CostCenterRepository centers,
            ApplicationEventPublisher events) {

        this.applications = applications;
        this.decisions = decisions;
        this.centers = centers;
        this.events = events;
    }

    @Transactional
    public ApplicationView create(
            CreateApplication input, Authentication user) {

        CostCenter center = centers.findById(input.costCenterId())
            .orElseThrow(() ->
                ApiErrors.badRequest("Unknown cost center"));

        if (!center.getCategory().getId().equals(input.categoryId()))
            throw ApiErrors.badRequest(
                "Cost center must belong to category");

        var ia = applications.save(
            new InvestmentApplication(input, center, user.getName()));
        
        events.publishEvent(
            new BusinessMetrics.SubmittedEvent());

        return view(ia, true);
    }

    @Transactional
    public ApplicationView decide(
            long id, MakeDecision input, Authentication user) {

        // Lock the parent application until transaction commit.
        var ia = applications.findForDecision(id)
            .orElseThrow(ApiErrors::notFound);

        if (ia.requester.equals(user.getName()))
            throw ApiErrors.forbidden(
                "Cannot decide your own application");

        if (ia.status != Status.PENDING)
            throw ApiErrors.conflict(
                "Application is already finalized");

        if (decisions.existsByApplicationIdAndApprover(
                id, user.getName()))
            throw ApiErrors.conflict(
                "Approver has already decided");

        decisions.saveAndFlush(
            new Decision(ia, user.getName(), input));

        events.publishEvent(
            new BusinessMetrics.DecisionRecordedEvent());

        long approvals =
            decisions.countByApplicationIdAndDecisionType(
                id, DecisionType.APPROVE);

        ia.apply(input.decision(), approvals);

        if (ia.status != Status.PENDING) {

            Instant finalizedAt = Instant.now();

            events.publishEvent(
                new FinalizedEvent(
                    id, ia.requester, ia.status, finalizedAt));

            events.publishEvent(
                new BusinessMetrics.ProcessingCompletedEvent(
                    ia.createdAt, finalizedAt));
        }

        return view(ia, true);
    }

    @Transactional(readOnly = true)
    public ApplicationView get(long id, Authentication user) {

        var ia = applications.findById(id)
            .orElseThrow(ApiErrors::notFound);

        if (!isApprover(user) &&
                !ia.requester.equals(user.getName()))
            throw ApiErrors.notFound();

        return view(ia, true);
    }

    @Transactional(readOnly = true)
    public ApplicationPage list(
            Status status, int page, int size,
            Authentication user) {

        if (page < 0 || size < 1 || size > 100)
            throw ApiErrors.badRequest(
                "page >= 0 and size between 1 and 100 required");

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        Page<InvestmentApplication> result;

        if (isApprover(user))
            result = status == null
                ? applications.findAll(pageable)
                : applications.findByStatus(status, pageable);
        else
            result = status == null
                ? applications.findByRequester(
                    user.getName(), pageable)
                : applications.findByRequesterAndStatus(
                    user.getName(), status, pageable);

        return new ApplicationPage(
            result.map(ia -> view(ia, false)).getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages());
    }

    private boolean isApprover(Authentication user) {
        return user.getAuthorities().stream()
            .anyMatch(a ->
                a.getAuthority().equals("ROLE_APPROVER"));
    }

    private ApplicationView view(
            InvestmentApplication ia, boolean history) {

        var center = ia.costCenter;

        List<DecisionView> entries = history
            ? decisions
                .findByApplicationIdOrderByCreatedAtAscIdAsc(ia.id)
                .stream()
                .map(d -> new DecisionView(
                    d.id,
                    d.approver,
                    d.decisionType,
                    d.comment,
                    d.createdAt))
                .toList()
            : List.of();

        long count =
            decisions.countByApplicationIdAndDecisionType(
                ia.id, DecisionType.APPROVE);

        return new ApplicationView(
            ia.id,
            ia.title,
            ia.description,
            ia.amount,
            ia.currency,
            ia.requester,
            new Reference(
                center.getCategory().getId(),
                center.getCategory().getName()),
            new Reference(
                center.getId(),
                center.getName()),
            ia.requiredApprovers,
            count,
            ia.status,
            ia.createdAt,
            entries);
    }
}