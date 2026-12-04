package et.bunnabank.customer360.security;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Row-level scope checks.
 *
 * <p>Head-office roles (Super Admin, Compliance and IT Admin) are bank-wide.
 * Branch roles (Branch Manager, Officer, Teller) are restricted to the branch
 * code stored on their own user record. A branch role with no branch code is
 * fail-closed: it is not treated as bank-wide and cannot read any branch data.
 * Registration and user administration prevent such accounts from being
 * created.</p>
 */
@Service
public class AccessService {

    /**
     * Sentinel returned by {@link #scopeBranch(AppUser)} for a branch role that
     * has no branch assigned. Repository filters therefore match no rows rather
     * than being skipped as if the user were bank-wide.
     */
    public static final String NO_BRANCH_SCOPE = "__no_branch__";

    public boolean canAccess(AppUser user, Account account) {
        if (user == null || account == null) return false;
        return switch (user.getRole()) {
            case SUPER_ADMIN, COMPLIANCE, IT_ADMIN -> true;
            case BRANCH_MANAGER, OFFICER, TELLER ->
                    user.getBranchCode() != null
                            && !user.getBranchCode().isBlank()
                            && user.getBranchCode().equals(account.getBranchCode());
        };
    }

    public void assertCanAccess(AppUser user, Account account) {
        if (!canAccess(user, account)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account belongs to another branch");
        }
    }

    /** True when the user is allowed to work across every branch. */
    public boolean isBankWide(AppUser user) {
        if (user == null) return false;
        return switch (user.getRole()) {
            case SUPER_ADMIN, COMPLIANCE, IT_ADMIN -> true;
            case BRANCH_MANAGER, OFFICER, TELLER -> false;
        };
    }

    /**
     * The branch a user is restricted to, or {@code null} when the user is
     * bank-wide. Callers can use this to filter repository queries. A branch
     * role without a branch returns {@link #NO_BRANCH_SCOPE}, which matches no
     * real branch and therefore fails closed.
     */
    public String scopeBranch(AppUser user) {
        if (isBankWide(user)) return null;
        String branchCode = user.getBranchCode();
        return branchCode == null || branchCode.isBlank() ? NO_BRANCH_SCOPE : branchCode;
    }

    public boolean canAccessBranch(AppUser user, String branchCode) {
        if (user == null) return false;
        if (isBankWide(user)) return true;
        return branchCode != null && branchCode.equals(user.getBranchCode());
    }

    public void assertCanAccessBranch(AppUser user, String branchCode, String message) {
        if (!canAccessBranch(user, branchCode)) {
            throw new ApiException(HttpStatus.FORBIDDEN, message);
        }
    }

    public void assertCanManageUser(AppUser actor, AppUser target) {
        if (actor == null || target == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot manage this user");
        }
        if (!canAccessBranch(actor, target.getBranchCode())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This user belongs to another branch");
        }
    }
}
