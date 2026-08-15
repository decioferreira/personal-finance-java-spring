package dev.decio.personalfinance.service;

public class CategoryInUseException extends RuntimeException {

    public CategoryInUseException(String name) {
        super("Category still has spending entries: " + name);
    }
}
