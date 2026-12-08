package dev.xmasquiz.common;

import java.util.List;

/**
 * A page of results in the Relay "connection" shape: edges (each with its own cursor) plus
 * page info. Generic so every paginated list in the schema maps to it.
 */
public record Connection<T>(List<Edge<T>> edges, PageInfo pageInfo) {

    public record Edge<T>(String cursor, T node) {
    }

    public record PageInfo(boolean hasNextPage, String endCursor) {
    }
}
