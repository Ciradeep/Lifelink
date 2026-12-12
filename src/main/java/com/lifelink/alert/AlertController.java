package com.lifelink.alert;

import com.lifelink.alert.dto.RespondRequest;
import com.lifelink.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping("/{alertId}/respond")
    public Map<String, String> respond(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long alertId,
            @Valid @RequestBody RespondRequest request
    ) {
        var decision = alertService.respond(principal.getId(), alertId, request.decision());
        return Map.of("decision", decision.name());
    }
}
