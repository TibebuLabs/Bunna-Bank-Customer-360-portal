package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.CreateSmsTemplateRequest;
import et.bunnabank.customer360.dto.InboundSmsRequest;
import et.bunnabank.customer360.dto.InboundSmsResponse;
import et.bunnabank.customer360.dto.SendSmsRequest;
import et.bunnabank.customer360.dto.SmsMessageDto;
import et.bunnabank.customer360.dto.SmsStatsDto;
import et.bunnabank.customer360.dto.SmsTemplateDto;
import et.bunnabank.customer360.service.SmsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sms")
public class SmsController {

    private final SmsService smsService;

    public SmsController(SmsService smsService) {
        this.smsService = smsService;
    }

    @GetMapping("/templates")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsTemplateDto> templates() {
        return smsService.templates();
    }

    @PostMapping("/templates")
    @PreAuthorize("hasAuthority('sms:send')")
    public SmsTemplateDto createTemplate(@Valid @RequestBody CreateSmsTemplateRequest request,
                                         Authentication authentication) {
        return smsService.createTemplate(request, authentication.getName());
    }

    @GetMapping("/messages")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsMessageDto> messages() {
        return smsService.messages();
    }

    @GetMapping("/messages/{phone}")
    @PreAuthorize("hasAuthority('sms:view')")
    public List<SmsMessageDto> messagesForPhone(@PathVariable String phone) {
        return smsService.messagesForPhone(phone);
    }

    @PostMapping("/send")
    @PreAuthorize("hasAuthority('sms:send')")
    public SmsMessageDto send(@Valid @RequestBody SendSmsRequest request, Authentication authentication) {
        return smsService.send(authentication.getName(), request);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('sms:view')")
    public SmsStatsDto stats() {
        return smsService.stats();
    }

    /**
     * Webhook used by an SMS gateway. Authenticated with a shared token, not a staff JWT.
     */
    @PostMapping("/inbound")
    public InboundSmsResponse inbound(@RequestHeader(value = "X-Inbound-Token", required = false) String token,
                                      @Valid @RequestBody InboundSmsRequest request) {
        return smsService.inbound(token, request);
    }
}
