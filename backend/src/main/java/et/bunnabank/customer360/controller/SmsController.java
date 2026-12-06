package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.BulkSmsRequest;
import et.bunnabank.customer360.dto.BulkSmsResponse;
import et.bunnabank.customer360.dto.CreateSmsTemplateRequest;
import et.bunnabank.customer360.dto.InboundSmsRequest;
import et.bunnabank.customer360.dto.InboundSmsResponse;
import et.bunnabank.customer360.dto.SendSmsRequest;
import et.bunnabank.customer360.dto.SmsAnalyticsDto;
import et.bunnabank.customer360.dto.SmsDeliveryCallbackRequest;
import et.bunnabank.customer360.dto.SmsDetailDto;
import et.bunnabank.customer360.dto.SmsMessageDto;
import et.bunnabank.customer360.dto.SmsOptOutDto;
import et.bunnabank.customer360.dto.SmsStatsDto;
import et.bunnabank.customer360.dto.SmsTemplateDto;
import et.bunnabank.customer360.service.SmsService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sms")
public class SmsController {

    private final SmsService smsService;

    public SmsController(SmsService smsService) {
        this.smsService = smsService;
    }

    // ------------------------------------------------------------------
    // Templates
    // ------------------------------------------------------------------

    @GetMapping("/templates")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsTemplateDto> templates() {
        return smsService.templates();
    }

    @PostMapping("/templates")
    @PreAuthorize("hasAuthority('sms:template:manage')")
    public SmsTemplateDto createTemplate(@Valid @RequestBody CreateSmsTemplateRequest request,
                                         Authentication authentication) {
        return smsService.createTemplate(request, authentication.getName());
    }

    // ------------------------------------------------------------------
    // Outbound messages
    // ------------------------------------------------------------------

    @GetMapping("/messages")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsMessageDto> messages(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "100") int limit,
            Authentication authentication
    ) {
        return smsService.messages(status, category, q, from, to, limit, authentication.getName());
    }

    @GetMapping("/messages/phone/{phone}")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsMessageDto> messagesForPhone(@PathVariable String phone, Authentication authentication) {
        return smsService.messagesForPhone(phone, authentication.getName());
    }

    @GetMapping("/messages/{id}")
    @PreAuthorize("hasAuthority('sms:view')")
    public SmsDetailDto messageDetail(@PathVariable Long id, Authentication authentication) {
        return smsService.messageDetail(id, authentication.getName());
    }

    @PostMapping("/messages/{id}/retry")
    @PreAuthorize("hasAuthority('sms:send')")
    public SmsMessageDto retry(@PathVariable Long id, Authentication authentication) {
        return smsService.retry(id, authentication.getName());
    }

    @PostMapping("/messages/{id}/cancel")
    @PreAuthorize("hasAuthority('sms:send')")
    public SmsMessageDto cancel(@PathVariable Long id, Authentication authentication) {
        return smsService.cancel(id, authentication.getName());
    }

    @PostMapping("/send")
    @PreAuthorize("hasAuthority('sms:send')")
    public SmsMessageDto send(@Valid @RequestBody SendSmsRequest request, Authentication authentication) {
        return smsService.send(authentication.getName(), request);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAuthority('sms:send')")
    public BulkSmsResponse bulk(@Valid @RequestBody BulkSmsRequest request, Authentication authentication) {
        return smsService.sendBulk(authentication.getName(), request);
    }

    // ------------------------------------------------------------------
    // Delivery, analytics, preferences
    // ------------------------------------------------------------------

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('sms:view')")
    public SmsStatsDto stats(Authentication authentication) {
        return smsService.stats(authentication.getName());
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAuthority('sms:view')")
    public SmsAnalyticsDto analytics(Authentication authentication) {
        return smsService.analytics(authentication.getName());
    }

    @GetMapping("/opt-outs")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsOptOutDto> optOuts(Authentication authentication) {
        return smsService.optOuts(authentication.getName());
    }

    @PostMapping("/opt-outs/{phone}/restore")
    @PreAuthorize("hasAuthority('sms:send')")
    public SmsOptOutDto restoreOptOut(@PathVariable String phone, Authentication authentication) {
        return smsService.restoreOptOut(phone, authentication.getName());
    }

    /**
     * Delivery receipt posted by an SMS gateway. Authenticated with a shared token.
     */
    @PostMapping("/callback")
    public SmsMessageDto callback(@RequestHeader(value = "X-Sms-Token", required = false) String token,
                                  @Valid @RequestBody SmsDeliveryCallbackRequest request) {
        return smsService.callback(token, request);
    }

    /**
     * Webhook used by an SMS gateway for inbound customer messages.
     */
    @PostMapping("/inbound")
    public InboundSmsResponse inbound(@RequestHeader(value = "X-Inbound-Token", required = false) String token,
                                      @Valid @RequestBody InboundSmsRequest request) {
        return smsService.inbound(token, request);
    }
}
