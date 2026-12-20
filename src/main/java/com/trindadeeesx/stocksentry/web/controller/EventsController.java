package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import com.trindadeeesx.stocksentry.application.common.TooManyRequestsException;
import com.trindadeeesx.stocksentry.application.events.SseHub;
import com.trindadeeesx.stocksentry.application.events.SseTicketService;
import com.trindadeeesx.stocksentry.application.events.SseTicketService.TicketOwner;
import com.trindadeeesx.stocksentry.domain.user.User;
import com.trindadeeesx.stocksentry.infraestructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@Tag(name = "Real-time events", description = "Server-Sent Events stream with `alert`, `config` and `heartbeat` events.")
@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
public class EventsController {

    private final SseTicketService ticketService;
    private final SseHub sseHub;
    private final SecurityUtils securityUtils;

    /** Autenticado pelo JWT normal. Devolve um ticket de 30s e uso único. */
    @Operation(summary = "Get a stream ticket", description = "Single-use ticket valid for 30 seconds, so the JWT never goes in a URL. Up to 5 pending tickets per user.")
    @PostMapping("/ticket")
    public Map<String, String> ticket() {
        User user = securityUtils.getCurrentUser();
        return Map.of("ticket", ticketService.issue(user.getId(), user.getTenant().getId()));
    }

    /** Público no SecurityConfig: o ticket é a autenticação. */
    @Operation(summary = "Open the event stream", description = "Opens the SSE stream with a ticket from `POST /events/ticket`. Up to 50 streams per company; heartbeat every 25 s.")
    @SecurityRequirements
    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam(required = false) String ticket) {
        TicketOwner owner = ticketService.consume(ticket)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        try {
            return sseHub.subscribe(owner.tenantId());
        } catch (TooManyRequestsException e) {
            // Rota text/event-stream: o corpo {"error"} não tem conversor, só o status.
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, e.getMessage());
        }
    }
}
