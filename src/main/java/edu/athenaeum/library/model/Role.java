package edu.athenaeum.library.model;

public enum Role {
    LIBRARIAN("Librarian"),
    MEMBER("Member");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
