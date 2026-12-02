package et.bunnabank.customer360.repository;

import et.bunnabank.customer360.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findAllByOrderByRegionAscNameAsc();

    Optional<Branch> findBySolId(Integer solId);

    boolean existsBySolId(Integer solId);
}
