package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.BranchDto;
import et.bunnabank.customer360.dto.BranchListResponse;
import et.bunnabank.customer360.dto.CreateBranchRequest;
import et.bunnabank.customer360.service.BranchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customer:view')")
    public BranchListResponse list(Authentication authentication) {
        return branchService.list(authentication.getName());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('branch:manage')")
    public ResponseEntity<BranchDto> create(@Valid @RequestBody CreateBranchRequest request,
                                            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(branchService.create(request, authentication.getName()));
    }
}
