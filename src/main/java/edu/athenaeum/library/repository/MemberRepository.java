package edu.athenaeum.library.repository;

import edu.athenaeum.library.model.Member;
import edu.athenaeum.library.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByMemberCodeIgnoreCase(String memberCode);

    boolean existsByMemberCodeIgnoreCaseAndIdNot(String memberCode, Long id);

    List<Member> findByActiveTrueOrderByFullNameAsc();

    List<Member> findByRoleOrderByFullNameAsc(Role role);

    long countByRole(Role role);

    @Query("SELECT m FROM Member m WHERE " +
           "(:query IS NULL OR LOWER(m.fullName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           " OR LOWER(m.email) LIKE LOWER(CONCAT('%', :query, '%')) " +
           " OR LOWER(m.memberCode) LIKE LOWER(CONCAT('%', :query, '%')) " +
           " OR LOWER(COALESCE(m.department, '')) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "AND (:status IS NULL " +
           "     OR (:status = 'active' AND m.active = true) " +
           "     OR (:status = 'inactive' AND m.active = false)) " +
           "ORDER BY m.role ASC, m.fullName ASC")
    List<Member> searchMembers(@Param("query") String query,
                               @Param("status") String status);
}
