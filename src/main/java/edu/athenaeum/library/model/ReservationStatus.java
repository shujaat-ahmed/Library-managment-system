package edu.athenaeum.library.model;

public enum ReservationStatus {
    WAITING("Waiting"),
    READY("Ready for Pickup"),
    FULFILLED("Fulfilled"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired");

    private final String displayName;

    ReservationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
