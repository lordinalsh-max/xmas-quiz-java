package dev.xmasquiz.common;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Base64;

/**
 * Opaque pagination cursors for keyset ("seek") pagination. A cursor encodes the sort key of
 * the last row on a page, here {@code (timestamp, id)}; the next page is "rows after that key".
 * <p>
 * Base64 makes it opaque: clients must pass it back unchanged and can't depend on its format,
 * so it can change later without breaking them.
 */
public final class Cursors {

    public record Position(OffsetDateTime timestamp, long id) {
    }

    private Cursors() {
    }

    public static String encode(OffsetDateTime timestamp, long id) {
        var raw = timestamp + "|" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static Position decode(String cursor) {
        try {
            var raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            var separator = raw.lastIndexOf('|');
            return new Position(OffsetDateTime.parse(raw.substring(0, separator)), Long.parseLong(raw.substring(separator + 1)));
        } catch (IllegalArgumentException | DateTimeParseException | IndexOutOfBoundsException e) {
            throw new InvalidArgumentException("Invalid cursor: pass back an endCursor exactly as returned");
        }
    }
}
