package dev.decio.personalfinance.config;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.spi.SQLExceptionConversionDelegate;
import org.hibernate.internal.util.JdbcExceptionHelper;

/**
 * Hibernate's {@code org.hibernate.community.dialect.SQLiteDialect} (7.4.1)
 * does not classify SQLite's constraint-violation error code (19, e.g.
 * SQLITE_CONSTRAINT_UNIQUE) as a {@link ConstraintViolationException}, so
 * violations of our database-level constraints (unique email, unique
 * category name, unique monthly income per month, ...) surface as an opaque
 * JpaSystemException instead of Spring's DataIntegrityViolationException.
 * This subclass adds that mapping; everything else is inherited unchanged.
 */
public class PersonalFinanceSQLiteDialect extends org.hibernate.community.dialect.SQLiteDialect {

    private static final int SQLITE_CONSTRAINT = 19;

    @Override
    public SQLExceptionConversionDelegate buildSQLExceptionConversionDelegate() {
        SQLExceptionConversionDelegate parentDelegate = super.buildSQLExceptionConversionDelegate();
        return (sqlException, message, sql) -> {
            int primaryErrorCode = JdbcExceptionHelper.extractErrorCode(sqlException) & 0xFF;
            if (primaryErrorCode == SQLITE_CONSTRAINT) {
                return new ConstraintViolationException(
                        message, sqlException, sql,
                        getViolatedConstraintNameExtractor().extractConstraintName(sqlException));
            }
            return parentDelegate != null ? parentDelegate.convert(sqlException, message, sql) : null;
        };
    }
}
