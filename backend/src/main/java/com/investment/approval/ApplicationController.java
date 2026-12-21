package com.investment.approval;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.investment.approval.ApiModels.ApplicationPage;
import com.investment.approval.ApiModels.ApplicationView;
import com.investment.approval.ApiModels.CreateApplication;
import com.investment.approval.ApiModels.MakeDecision;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationView create(
            @Valid @RequestBody CreateApplication input,
            Authentication user) {

        return service.create(input, user);
    }

    @GetMapping
    public ApplicationPage list(
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication user) {

        return service.list(status, page, size, user);
    }

    @GetMapping("/{id}")
    public ApplicationView get(
            @PathVariable long id,
            Authentication user) {

        return service.get(id, user);
    }

    @PostMapping("/{id}/decisions")
    public ApplicationView decide(
            @PathVariable long id,
            @Valid @RequestBody MakeDecision input,
            Authentication user) {

        return service.decide(id, input, user);
    }
}