package dev.decio.personalfinance.service;

public class DuplicateCategoryNameException extends RuntimeException {

    public DuplicateCategoryNameException(String name) {
        super("Category already exists: " + name);
    }
}
