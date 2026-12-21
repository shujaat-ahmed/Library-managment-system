package edu.athenaeum.library.service;

import edu.athenaeum.library.dto.MemberForm;
import edu.athenaeum.library.exception.LibraryBusinessException;
import edu.athenaeum.library.model.LoanStatus;
import edu.athenaeum.library.model.Member;
import edu.athenaeum.library.model.Role;
import edu.athenaeum.library.repository.LoanRepository;
import edu.athenaeum.library.repository.MemberRepository;
import edu.athenaeum.library.repository.ReservationRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberService(MemberRepository memberRepository,
                         LoanRepository loanRepository,
                         ReservationRepository reservationRepository,
                         PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.reservationRepository = reservationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Member> searchMembers(String query, String status) {
        String cleanQuery = (query == null || query.isBlank()) ? null : query.trim();
        String cleanStatus = (status == null || status.isBlank() || "all".equalsIgnoreCase(status)) ? null : status.trim().toLowerCase();
        return memberRepository.searchMembers(cleanQuery, cleanStatus);
    }

    public List<Member> findActiveMembers() {
        return memberRepository.findByActiveTrueOrderByFullNameAsc();
    }

    public Member getById(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new LibraryBusinessException("Member account not found."));
    }

    public Member getByEmail(String email) {
        return memberRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new LibraryBusinessException("Account not found for " + email + "."));
    }

    public long countMembersByRole(Role role) {
        return memberRepository.countByRole(role);
    }

    public String suggestNextMemberCode() {
        long next = memberRepository.count() + 101;
        String candidate = "STU-" + LocalDate.now().getYear() + "-" + next;
        while (memberRepository.existsByMemberCodeIgnoreCase(candidate)) {
            next++;
            candidate = "STU-" + LocalDate.now().getYear() + "-" + next;
        }
        return candidate;
    }

    @Transactional
    public Member createMember(MemberForm form) {
        String email = form.getEmail().trim().toLowerCase();
        String code = form.getMemberCode().trim().toUpperCase();

        if (memberRepository.existsByEmailIgnoreCase(email)) {
            throw new LibraryBusinessException("An account with email \"" + email + "\" already exists.");
        }
        if (memberRepository.existsByMemberCodeIgnoreCase(code)) {
            throw new LibraryBusinessException("Library card ID \"" + code + "\" is already assigned.");
        }
        if (form.getPassword() == null || form.getPassword().trim().length() < 6) {
            throw new LibraryBusinessException("Password must be at least 6 characters long for new accounts.");
        }

        Member member = new Member();
        member.setMemberCode(code);
        member.setFullName(form.getFullName().trim());
        member.setEmail(email);
        member.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
        member.setPhone(trimOrNull(form.getPhone()));
        member.setDepartment(form.getDepartment().trim());
        member.setRole(form.getRole());
        member.setActive(form.isActive());
        member.setJoinedDate(LocalDate.now());
        return memberRepository.save(member);
    }

    @Transactional
    public Member updateMember(Long id, MemberForm form) {
        Member member = getById(id);
        String email = form.getEmail().trim().toLowerCase();
        String code = form.getMemberCode().trim().toUpperCase();

        if (memberRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new LibraryBusinessException("Another account already uses email \"" + email + "\".");
        }
        if (memberRepository.existsByMemberCodeIgnoreCaseAndIdNot(code, id)) {
            throw new LibraryBusinessException("Library card ID \"" + code + "\" is already assigned to another member.");
        }

        member.setMemberCode(code);
        member.setFullName(form.getFullName().trim());
        member.setEmail(email);
        member.setPhone(trimOrNull(form.getPhone()));
        member.setDepartment(form.getDepartment().trim());
        member.setRole(form.getRole());
        member.setActive(form.isActive());

        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            if (form.getPassword().trim().length() < 6) {
                throw new LibraryBusinessException("New password must be at least 6 characters long.");
            }
            member.setPasswordHash(passwordEncoder.encode(form.getPassword().trim()));
        }
        return memberRepository.save(member);
    }

    @Transactional
    public void deleteMember(Long id, Long currentUserId) {
        Member member = getById(id);
        if (member.getId().equals(currentUserId)) {
            throw new LibraryBusinessException("You cannot delete your own active account while signed in.");
        }
        if (loanRepository.existsByMemberIdAndStatus(id, LoanStatus.ACTIVE)) {
            throw new LibraryBusinessException(
                "Cannot delete " + member.getFullName() + " while they have active loans. Return their borrowed books first."
            );
        }
        reservationRepository.deleteByMemberId(id);
        loanRepository.deleteByMemberId(id);
        memberRepository.delete(member);
    }

    public MemberForm toForm(Member member) {
        MemberForm form = new MemberForm();
        form.setId(member.getId());
        form.setMemberCode(member.getMemberCode());
        form.setFullName(member.getFullName());
        form.setEmail(member.getEmail());
        form.setPhone(member.getPhone());
        form.setDepartment(member.getDepartment());
        form.setRole(member.getRole());
        form.setActive(member.isActive());
        return form;
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
