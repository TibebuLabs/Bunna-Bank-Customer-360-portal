package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.CreateUnlockRequest;
import et.bunnabank.customer360.dto.OtpConfirmRequest;
import et.bunnabank.customer360.dto.OtpResponse;
import et.bunnabank.customer360.dto.UnlockDecisionRequest;
import et.bunnabank.customer360.dto.UnlockListResponse;
import et.bunnabank.customer360.dto.UnlockRequestDto;
import et.bunnabank.customer360.dto.UnlockStatsDto;
import et.bunnabank.customer360.service.UnlockService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/unlock")
@PreAuthorize("hasAuthority('account:unlock:view')")
public class UnlockController {

    private final UnlockService unlockService;

    public UnlockController(UnlockService unlockService) {
        this.unlockService = unlockService;
    }

    @GetMapping("/requests")
    public UnlockListResponse list(@RequestParam(value = "status", required = false) String status,
                                   Authentication authentication) {
        return unlockService.list(authentication.getName(), status);
    }

    @GetMapping("/stats")
    public UnlockStatsDto stats(Authentication authentication) {
        return unlockService.stats(authentication.getName());
    }

    @PostMapping("/requests")
    @PreAuthorize("hasAuthority('account:unlock:request')")
    public OtpResponse create(@Valid @RequestBody CreateUnlockRequest request,
                              Authentication authentication) {
        return unlockService.create(authentication.getName(), request);
    }

    @PostMapping("/requests/{id}/verify")
    @PreAuthorize("hasAuthority('account:unlock:request')")
    public UnlockRequestDto verify(@PathVariable Long id,
                                   @Valid @RequestBody OtpConfirmRequest request,
                                   Authentication authentication) {
        return unlockService.verifyOtp(authentication.getName(), id, request.code());
    }

    @PostMapping("/requests/{id}/approve")
    @PreAuthorize("hasAuthority('account:unlock:approve')")
    public UnlockRequestDto approve(@PathVariable Long id,
                                    @RequestBody(required = false) UnlockDecisionRequest request,
                                    Authentication authentication) {
        return unlockService.approve(authentication.getName(), id, request == null ? null : request.note());
    }

    @PostMapping("/requests/{id}/reject")
    @PreAuthorize("hasAuthority('account:unlock:approve')")
    public UnlockRequestDto reject(@PathVariable Long id,
                                   @RequestBody(required = false) UnlockDecisionRequest request,
                                   Authentication authentication) {
        return unlockService.reject(authentication.getName(), id, request == null ? null : request.note());
    }
}
