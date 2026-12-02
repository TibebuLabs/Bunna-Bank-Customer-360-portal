package et.bunnabank.customer360.security;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AppUser;
import org.springframework.stereotype.Service;

/**
 * Row-level scope checks. A null branch on the user means "demo / head office"
 * and is treated as bank-wide for the demo experience.
 */
@Service
public class AccessService {

    public boolean canAccess(AppUser user, Account account) {
        if (user == null || account == null) return false;
        return switch (user.getRole()) {
            case SUPER_ADMIN, COMPLIANCE, IT_ADMIN -> true;
            case BRANCH_MANAGER, OFFICER, TELLER ->
                    user.getBranchCode() == null
                            || user.getBranchCode().isBlank()
                            || user.getBranchCode().equals(account.getBranchCode());
        };
    }

    public void assertCanAccess(AppUser user, Account account) {
        if (!canAccess(user, account)) {
            throw new et.bunnabank.customer360.exception.ApiException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "This account belongs to another branch"
            );
        }
    }
}
