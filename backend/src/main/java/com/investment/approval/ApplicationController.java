package com.investment.approval;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import static com.investment.approval.ApiModels.*;

@RestController
@RequestMapping("/api/applications")
class ApplicationController {
    private final ApplicationService service;
    ApplicationController(ApplicationService service) { this.service = service; }

    @PostMapping
    @PreAuthorize("hasRole('REQUESTER')")
    public ResponseEntity<ApplicationView> create(@Valid @RequestBody CreateApplication input, Authentication user) {
        var created = service.create(input, user);
        return ResponseEntity.created(URI.create("/api/applications/" + created.id())).body(created);
    }

    @PostMapping("/{id}/decisions")
    @PreAuthorize("hasRole('APPROVER')")
    public ApplicationView decide(@PathVariable long id, @Valid @RequestBody MakeDecision input, Authentication user) {
        return service.decide(id, input, user);
    }

    @GetMapping("/{id}")
    public ApplicationView get(@PathVariable long id, Authentication user) { return service.get(id, user); }

    @GetMapping
    public ApplicationPage list(@RequestParam(required = false) Status status,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size, Authentication user) {
        return service.list(status, page, size, user);
    }
}
