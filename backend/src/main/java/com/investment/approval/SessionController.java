package com.investment.approval;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.investment.approval.ApiModels.Me;

@RestController
@RequestMapping("/api")
class SessionController {

    @GetMapping("/csrf")
    CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/me")
    Me me(Authentication user) {
        return new Me(
            user.getName(),
            user.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .toList()
        );
    }
}