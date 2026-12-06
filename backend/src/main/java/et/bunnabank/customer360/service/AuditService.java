package et.bunnabank.customer360.service;

import et.bunnabank.customer360.domain.AuditLog;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.dto.AuditLogDto;
import et.bunnabank.customer360.exception.ApiException;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.AuditLogRepository;
import et.bunnabank.customer360.security.AccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final AppUserRepository userRepository;
    private final AccessService accessService;

    public AuditService(AuditLogRepository repository, AppUserRepository userRepository, AccessService accessService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.accessService = accessService;
    }

    public void log(String actor, String action, String entityType, String entityId, String detail) {
        log(actor, action, entityType, entityId, detail, null);
    }

    public void log(String actor, String action, String entityType, String entityId, String detail,
                    String branchCode) {
        AuditLog entry = new AuditLog();
        entry.setActorUsername(actor);
        entry.setBranchCode(branchCode != null ? branchCode : userBranch(actor));
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetail(detail);

        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpServletRequest request = servletAttributes.getRequest();
            entry.setIpAddress(clientIp(request));
            entry.setUserAgent(truncate(request.getHeader("User-Agent"), 300));
        }

        repository.save(entry);
    }

    public List<AuditLogDto> recent(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        String branchCode = accessService.scopeBranch(user);
        List<AuditLog> logs = branchCode == null
                ? repository.findTop200ByOrderByCreatedAtDesc()
                : repository.findTop200ByBranchCodeOrderByCreatedAtDesc(branchCode);
        return logs.stream()
                .map(this::toDto)
                .toList();
    }

    private String userBranch(String username) {
        if (username == null) return null;
        return userRepository.findByUsername(username).map(AppUser::getBranchCode).orElse(null);
    }

    private AuditLogDto toDto(AuditLog log) {
        return new AuditLogDto(
                log.getId(),
                log.getActorUsername(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDetail(),
                log.getIpAddress(),
                log.getCreatedAt()
        );
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
