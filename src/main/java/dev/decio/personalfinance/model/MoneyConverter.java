package dev.decio.personalfinance.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * SQLite's NUMERIC-affinity storage converts inserted decimal text into
 * INTEGER or REAL storage class depending on whether it has a fractional
 * part, and its own value-to-text rendering (used when reading the column
 * back) does not preserve the original scale - "10.00" round-trips as "10",
 * "320.50" as "320.5". This converter re-normalizes to two decimal places on
 * every read (and write, for consistency before it ever reaches SQLite) so
 * every BigDecimal money value in the application has a stable, correct
 * display scale regardless of what SQLite's storage class happened to do.
 */
@Converter
public class MoneyConverter implements AttributeConverter<BigDecimal, BigDecimal> {

    private static final int MONEY_SCALE = 2;

    @Override
    public BigDecimal convertToDatabaseColumn(BigDecimal attribute) {
        return normalize(attribute);
    }

    @Override
    public BigDecimal convertToEntityAttribute(BigDecimal dbData) {
        return normalize(dbData);
    }

    private BigDecimal normalize(BigDecimal value) {
        return value == null ? null : value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
