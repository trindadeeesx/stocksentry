package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import com.trindadeeesx.stocksentry.application.push.PushNotificationService;
import com.trindadeeesx.stocksentry.domain.push.VapidPublicKeyResponse;
import com.trindadeeesx.stocksentry.web.dto.push.PushSubscribeRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Web Push", description = "Browser push subscriptions (VAPID).")
@RestController
@RequestMapping("/api/v1/push")
@RequiredArgsConstructor
public class PushController {

    private final PushNotificationService pushNotificationService;

    @Operation(summary = "Get the VAPID public key", description = "Used by the browser to create the push subscription.")
    @SecurityRequirements
    @GetMapping("/vapid-key")
    public VapidPublicKeyResponse getVapidKey() {
        return pushNotificationService.getPublicKey();
    }

    @Operation(summary = "Subscribe this device")
    @PostMapping("/subscribe")
    @ResponseStatus(HttpStatus.CREATED)
    public void subscribe(@RequestBody @Valid PushSubscribeRequest request) {
        pushNotificationService.subscribe(request);
    }

    @Operation(summary = "Unsubscribe a device")
    @DeleteMapping("/subscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@RequestParam String endpoint) {
        pushNotificationService.unsubscribe(endpoint);
    }
}