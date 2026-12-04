package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Branch;
import et.bunnabank.customer360.dto.BranchDto;
import et.bunnabank.customer360.dto.BranchListResponse;
import et.bunnabank.customer360.dto.CreateBranchRequest;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.BranchRepository;
import et.bunnabank.customer360.security.AccessService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final AppUserRepository userRepository;
    private final AccessService accessService;
    private final AuditService auditService;

    public BranchService(
            BranchRepository branchRepository,
            AppUserRepository userRepository,
            AccessService accessService,
            AuditService auditService
    ) {
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public BranchListResponse list(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        String scopeBranch = accessService.scopeBranch(user);
        List<BranchDto> branches = branchRepository.findAllByOrderByRegionAscNameAsc()
                .stream()
                .filter(branch -> scopeBranch == null
                        || scopeBranch.equals(String.valueOf(branch.getSolId())))
                .map(this::toDto)
                .toList();
        return new BranchListResponse(branches, branches.size());
    }

    @Transactional
    public BranchDto create(CreateBranchRequest request, String actor) {
        if (branchRepository.existsBySolId(request.solId())) {
            throw new ApiException(HttpStatus.CONFLICT, "A branch with SOL ID " + request.solId() + " already exists");
        }

        Branch branch = new Branch();
        branch.setSolId(request.solId());
        branch.setCode(request.code().trim().toUpperCase());
        branch.setName(request.name().trim());
        branch.setAmharicName(request.amharicName());
        branch.setPhone(request.phone());
        branch.setManager(request.manager());
        branch.setManagerPhone(request.managerPhone());
        branch.setAltPhone(request.altPhone());
        branch.setCsm(request.csm());
        branch.setCsmPhone(request.csmPhone());
        branch.setDistrict(request.district());
        branch.setRegion(request.region());
        branch.setLocation(request.location());
        branchRepository.save(branch);

        auditService.log(actor, "BRANCH_CREATE", "Branch", String.valueOf(branch.getId()), branch.getCode());
        return toDto(branch);
    }

    private BranchDto toDto(Branch branch) {
        return new BranchDto(
                branch.getSolId(),
                branch.getCode(),
                branch.getName(),
                branch.getAmharicName(),
                branch.getPhone(),
                branch.getManager(),
                branch.getManagerPhone(),
                branch.getAltPhone(),
                branch.getCsm(),
                branch.getCsmPhone(),
                branch.getDistrict(),
                branch.getRegion(),
                branch.getLocation()
        );
    }
}
