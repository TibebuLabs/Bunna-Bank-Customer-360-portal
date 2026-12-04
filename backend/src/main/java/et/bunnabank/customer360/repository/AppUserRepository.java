package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    List<AppUser> findAllByOrderByFullNameAsc();

    List<AppUser> findByBranchCodeOrderByFullNameAsc(String branchCode);

    Optional<AppUser> findFirstByRoleAndActiveTrue(Role role);
}
