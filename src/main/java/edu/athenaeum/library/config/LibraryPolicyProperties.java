package edu.athenaeum.library.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "library.policy")
public class LibraryPolicyProperties {

    private int loanDays = 14;
    private int renewalDays = 7;
    private int maxRenewals = 2;
    private int reservationHoldDays = 3;
    private BigDecimal dailyLateFee = new BigDecimal("0.50");

    public int getLoanDays() {
        return loanDays;
    }

    public void setLoanDays(int loanDays) {
        this.loanDays = loanDays;
    }

    public int getRenewalDays() {
        return renewalDays;
    }

    public void setRenewalDays(int renewalDays) {
        this.renewalDays = renewalDays;
    }

    public int getMaxRenewals() {
        return maxRenewals;
    }

    public void setMaxRenewals(int maxRenewals) {
        this.maxRenewals = maxRenewals;
    }

    public int getReservationHoldDays() {
        return reservationHoldDays;
    }

    public void setReservationHoldDays(int reservationHoldDays) {
        this.reservationHoldDays = reservationHoldDays;
    }

    public BigDecimal getDailyLateFee() {
        return dailyLateFee;
    }

    public void setDailyLateFee(BigDecimal dailyLateFee) {
        this.dailyLateFee = dailyLateFee;
    }
}
