package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.AlertActionRequest;
import et.bunnabank.customer360.dto.AlertRecordDto;
import et.bunnabank.customer360.dto.AlertRuleDto;
import et.bunnabank.customer360.dto.AlertRuleRequest;
import et.bunnabank.customer360.dto.AlertStatsDto;
import et.bunnabank.customer360.dto.ChannelEventDto;
import et.bunnabank.customer360.dto.ChannelIngestRequest;
import et.bunnabank.customer360.dto.ChannelIngestResponse;
import et.bunnabank.customer360.service.ChannelAlertService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Channel transaction-failure tracking and notification API.
 *
 * <p>Inbound path: channel switch -> POST /api/alerts/webhook/channel ->
 * rule matching -> alert record -> customer + operations SMS.</p>
 */
@RestController
@RequestMapping("/api/alerts")
public class ChannelAlertController {

    private final ChannelAlertService alertService;

    public ChannelAlertController(ChannelAlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('alert:view')")
    public List<AlertRecordDto> alerts(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "100") int limit,
            Authentication authentication
    ) {
        return alertService.alerts(status, severity, channel, eventType, q, from, to, limit,
                authentication.getName());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('alert:view')")
    public AlertStatsDto stats(Authentication authentication) {
        return alertService.stats(authentication.getName());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('alert:view')")
    public AlertRecordDto alert(@PathVariable Long id, Authentication authentication) {
        return alertService.alert(id, authentication.getName());
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("hasAuthority('alert:manage')")
    public AlertRecordDto acknowledge(@PathVariable Long id,
                                      @RequestBody(required = false) AlertActionRequest request,
                                      Authentication authentication) {
        return alertService.acknowledge(id, request != null ? request.note() : null, authentication.getName());
    }

    @PostMapping("/{id}/escalate")
    @PreAuthorize("hasAuthority('alert:manage')")
    public AlertRecordDto escalate(@PathVariable Long id,
                                   @RequestBody(required = false) AlertActionRequest request,
                                   Authentication authentication) {
        return alertService.escalate(id, request != null ? request.note() : null, authentication.getName());
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAuthority('alert:manage')")
    public AlertRecordDto resolve(@PathVariable Long id,
                                  @RequestBody(required = false) AlertActionRequest request,
                                  Authentication authentication) {
        return alertService.resolve(id, request != null ? request.note() : null, authentication.getName());
    }

    @PostMapping("/{id}/notify")
    @PreAuthorize("hasAuthority('alert:manage')")
    public AlertRecordDto notify(@PathVariable Long id,
                                 @RequestParam(defaultValue = "true") boolean customer,
                                 @RequestParam(defaultValue = "true") boolean operations,
                                 Authentication authentication) {
        return alertService.resendNotification(id, customer, operations, authentication.getName());
    }

    // ------------------------------------------------------------------
    // Rules
    // ------------------------------------------------------------------

    @GetMapping("/rules")
    @PreAuthorize("hasAuthority('alert:view')")
    public List<AlertRuleDto> rules() {
        return alertService.rules();
    }

    @PostMapping("/rules")
    @PreAuthorize("hasAuthority('alert:rule:manage')")
    public AlertRuleDto createRule(@Valid @RequestBody AlertRuleRequest request, Authentication authentication) {
        return alertService.createRule(request, authentication.getName());
    }

    @PutMapping("/rules/{id}")
    @PreAuthorize("hasAuthority('alert:rule:manage')")
    public AlertRuleDto updateRule(@PathVariable Long id, @Valid @RequestBody AlertRuleRequest request,
                                   Authentication authentication) {
        return alertService.updateRule(id, request, authentication.getName());
    }

    @PatchMapping("/rules/{id}/toggle")
    @PreAuthorize("hasAuthority('alert:rule:manage')")
    public AlertRuleDto toggleRule(@PathVariable Long id, @RequestParam boolean active,
                                   Authentication authentication) {
        return alertService.toggleRule(id, active, authentication.getName());
    }

    // ------------------------------------------------------------------
    // Raw channel events + ingestion
    // ------------------------------------------------------------------

    @GetMapping("/events")
    @PreAuthorize("hasAuthority('alert:view')")
    public List<ChannelEventDto> events(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "100") int limit,
            Authentication authentication
    ) {
        return alertService.events(channel, eventType, status, q, from, to, limit, authentication.getName());
    }

    /**
     * Staff simulation endpoint. Useful for demos and for the operations team
     * to replay an event without waiting for the channel gateway.
     */
    @PostMapping("/ingest")
    @PreAuthorize("hasAuthority('alert:manage')")
    public ChannelIngestResponse ingest(@Valid @RequestBody ChannelIngestRequest request,
                                        Authentication authentication) {
        return alertService.ingest(request, authentication.getName());
    }

    /**
     * Production webhook called by ATM switch / mobile banking / API gateway.
     * Authenticated with a shared token instead of a staff JWT.
     */
    @PostMapping("/webhook/channel")
    public ChannelIngestResponse webhook(@RequestHeader(value = "X-Channel-Token", required = false) String token,
                                         @Valid @RequestBody ChannelIngestRequest request) {
        return alertService.ingestWebhook(token, request);
    }
}
