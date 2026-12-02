package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.ReportSummaryDto;
import et.bunnabank.customer360.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAuthority('report:view')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public ReportSummaryDto summary(Authentication authentication) {
        return reportService.summary(authentication.getName());
    }
}
