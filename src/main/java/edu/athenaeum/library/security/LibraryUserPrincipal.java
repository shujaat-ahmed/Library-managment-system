package edu.athenaeum.library.security;

import edu.athenaeum.library.model.Member;
import edu.athenaeum.library.model.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class LibraryUserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final String fullName;
    private final String memberCode;
    private final Role role;
    private final boolean active;

    public LibraryUserPrincipal(Member member) {
        this.id = member.getId();
        this.email = member.getEmail();
        this.passwordHash = member.getPasswordHash();
        this.fullName = member.getFullName();
        this.memberCode = member.getMemberCode();
        this.role = member.getRole();
        this.active = member.isActive();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getMemberCode() {
        return memberCode;
    }

    public Role getRole() {
        return role;
    }

    public boolean isLibrarian() {
        return role == Role.LIBRARIAN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
