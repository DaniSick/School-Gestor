package dev.ledgerflow.core.shared.domain;

/**
 * What a user submitted, together with the problems found while reading it. Values that are missing or malformed are
 * null in {@code data} and have an entry in {@code errors}, so a use case can first check that the target exists, add
 * the problems only it can detect, and report all of them at once. After {@link #orThrow()} the data is complete.
 */
public record Submission<T>(T data, ValidationErrors errors) {

    /** Data that was read without problems. */
    public static <T> Submission<T> of(T data) {
        return new Submission<>(data, new ValidationErrors());
    }

    public T orThrow() {
        errors.throwIfAny();
        return data;
    }
}
