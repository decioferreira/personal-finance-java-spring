package dev.decio.personalfinance.controller;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SpendingEntryForm(
        @NotNull LocalDate date,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank String description,
        @NotNull Long categoryId) {
}
