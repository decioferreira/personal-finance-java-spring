package dev.decio.personalfinance.controller;

import jakarta.validation.constraints.NotBlank;

public record CategoryForm(@NotBlank String name) {
}
