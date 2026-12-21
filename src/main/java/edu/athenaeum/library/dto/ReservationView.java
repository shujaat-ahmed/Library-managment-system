package edu.athenaeum.library.dto;

import edu.athenaeum.library.model.Reservation;

public class ReservationView {
    private final Reservation reservation;
    private final long queuePosition;

    public ReservationView(Reservation reservation, long queuePosition) {
        this.reservation = reservation;
        this.queuePosition = queuePosition;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public long getQueuePosition() {
        return queuePosition;
    }
}
