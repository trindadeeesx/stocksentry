package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.trindadeeesx.stocksentry.application.alert.AlertReportService;
import com.trindadeeesx.stocksentry.application.alert.AlertService;
import com.trindadeeesx.stocksentry.web.dto.alert.AlertConfigRequest;
import com.trindadeeesx.stocksentry.web.dto.alert.AlertConfigResponse;
import com.trindadeeesx.stocksentry.web.dto.alert.AlertResponse;
import com.trindadeeesx.stocksentry.web.dto.alert.ReportResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Alerts", description = "Where critical-stock alerts go (e-mail or Web Push), their history and the summary report.")
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;
    private final AlertReportService alertReportService;

    @Operation(summary = "Add an alert destination")
    @PostMapping("/config")
    @ResponseStatus(HttpStatus.CREATED)
    public AlertConfigResponse createConfig(@RequestBody @Valid AlertConfigRequest request) {
        return alertService.createConfig(request);
    }

    @Operation(summary = "List alert destinations")
    @GetMapping("/config")
    public List<AlertConfigResponse> findConfigs() {
        return alertService.findConfigs();
    }

    @Operation(summary = "Remove an alert destination")
    @DeleteMapping("/config/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteConfig(@PathVariable UUID id) {
        alertService.deleteConfig(id);
    }

    @Operation(summary = "Alert history", description = "Alerts already sent, newest first, paginated.")
    @GetMapping("/history")
    public Page<AlertResponse> history(Pageable pageable) {
        return alertService.findAlertHistory(pageable);
    }

    @Operation(summary = "Send the stock report", description = "E-mails an HTML report of the last 7 or 30 days to every e-mail destination. 422 without destinations, 502 if the provider fails, once per minute per company.")
    @PostMapping("/report")
    public ReportResponse report(@RequestParam int days) {
        return alertReportService.sendReport(days);
    }
}
