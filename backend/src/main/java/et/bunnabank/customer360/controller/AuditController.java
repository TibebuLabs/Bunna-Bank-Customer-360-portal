package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.AuditLogDto;
import et.bunnabank.customer360.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasAuthority('audit:view')")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/logs")
    public List<AuditLogDto> logs(Authentication authentication) {
        return auditService.recent(authentication.getName());
    }
}
