package edu.athenaeum.library.dto;

import edu.athenaeum.library.model.Role;
import jakarta.validation.constraints.*;

public class MemberForm {

    private Long id;

    @NotBlank(message = "Library card ID is required.")
    @Size(min = 3, max = 32, message = "Card ID must be between 3 and 32 characters.")
    @Pattern(regexp = "^[A-Za-z0-9\\-]+$", message = "Card ID may only contain letters, numbers, and hyphens.")
    private String memberCode;

    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
    private String fullName;

    @NotBlank(message = "Email address is required.")
    @Email(message = "Please provide a valid email address.")
    @Size(max = 150, message = "Email must not exceed 150 characters.")
    private String email;

    @Size(max = 100, message = "Password must not exceed 100 characters.")
    private String password;

    @Size(max = 40, message = "Phone number must not exceed 40 characters.")
    private String phone;

    @NotBlank(message = "Department or program is required.")
    @Size(max = 100, message = "Department must not exceed 100 characters.")
    private String department;

    @NotNull(message = "Role is required.")
    private Role role = Role.MEMBER;

    private boolean active = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMemberCode() {
        return memberCode;
    }

    public void setMemberCode(String memberCode) {
        this.memberCode = memberCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
