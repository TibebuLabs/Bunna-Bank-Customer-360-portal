package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.CbsActionRequest;
import et.bunnabank.customer360.dto.CbsResetPasswordResponse;
import et.bunnabank.customer360.dto.CbsUnlockRequest;
import et.bunnabank.customer360.dto.CbsUserDto;
import et.bunnabank.customer360.dto.CbsUserListResponse;
import et.bunnabank.customer360.dto.CbsUserStatsDto;
import et.bunnabank.customer360.service.CbsUserService;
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
@RequestMapping("/api/cbs-users")
public class CbsUserController {

    private final CbsUserService cbsUserService;

    public CbsUserController(CbsUserService cbsUserService) {
        this.cbsUserService = cbsUserService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('cbs:user:view')")
    public CbsUserListResponse list(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "query", required = false) String query,
            Authentication authentication
    ) {
        return cbsUserService.list(authentication.getName(), status, query);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('cbs:user:view')")
    public CbsUserStatsDto stats(Authentication authentication) {
        return cbsUserService.stats(authentication.getName());
    }

    @PostMapping("/unlock")
    @PreAuthorize("hasAuthority('cbs:user:unlock')")
    public CbsUserDto unlock(@Valid @RequestBody CbsUnlockRequest request,
                             Authentication authentication) {
        return cbsUserService.unlock(authentication.getName(), request.userId(), request.remarks());
    }

    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasAuthority('cbs:user:unlock')")
    public CbsUserDto unlockById(@PathVariable Long id,
                                 @RequestBody(required = false) CbsActionRequest request,
                                 Authentication authentication) {
        return cbsUserService.unlockById(
                authentication.getName(), id, request == null ? null : request.remarks());
    }

    @PostMapping("/{id}/lock")
    @PreAuthorize("hasAuthority('cbs:user:manage')")
    public CbsUserDto lock(@PathVariable Long id,
                           @RequestBody(required = false) CbsActionRequest request,
                           Authentication authentication) {
        return cbsUserService.lock(authentication.getName(), id, request == null ? null : request.remarks());
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('erp:password:reset')")
    public CbsResetPasswordResponse resetPassword(@PathVariable Long id,
                                                  Authentication authentication) {
        return cbsUserService.resetErpPassword(authentication.getName(), id);
    }
}
