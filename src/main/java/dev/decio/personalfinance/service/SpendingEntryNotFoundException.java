package dev.decio.personalfinance.service;

public class SpendingEntryNotFoundException extends RuntimeException {

    public SpendingEntryNotFoundException(Long entryId) {
        super("Spending entry not found: " + entryId);
    }
}
