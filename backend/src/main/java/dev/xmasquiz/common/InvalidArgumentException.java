package dev.xmasquiz.common;

/**
 * A query argument the client got wrong (e.g. a tampered cursor). Queries have no payload
 * union, so this becomes a top-level {@code BAD_REQUEST} error.
 */
public class InvalidArgumentException extends RuntimeException {

    public InvalidArgumentException(String message) {
        super(message);
    }
}
