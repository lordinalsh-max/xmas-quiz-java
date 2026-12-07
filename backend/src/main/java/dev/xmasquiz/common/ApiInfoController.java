package dev.xmasquiz.common;

import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * Smallest possible schema-first resolver: {@code @QueryMapping} binds this method to
 * {@code Query.apiVersion} in common.graphqls by method name.
 */
@Controller
class ApiInfoController {

    static final String API_VERSION = "0.1.0";

    @QueryMapping
    String apiVersion() {
        return API_VERSION;
    }
}
