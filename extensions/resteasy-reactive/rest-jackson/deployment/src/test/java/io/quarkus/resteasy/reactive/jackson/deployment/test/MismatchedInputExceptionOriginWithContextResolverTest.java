package io.quarkus.resteasy.reactive.jackson.deployment.test;

import jakarta.ws.rs.ext.ContextResolver;
import jakarta.ws.rs.ext.Provider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.resteasy.reactive.jackson.deployment.test.MismatchedInputExceptionOriginTest.Body;
import io.quarkus.resteasy.reactive.jackson.deployment.test.MismatchedInputExceptionOriginTest.Dto;
import io.quarkus.resteasy.reactive.jackson.deployment.test.MismatchedInputExceptionOriginTest.ParsingResource;
import io.quarkus.test.QuarkusExtensionTest;
import io.restassured.RestAssured;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Same as {@link MismatchedInputExceptionOriginTest}, with the fully featured Jackson reader, used when the application
 * provides a {@link ContextResolver} for {@link ObjectMapper}.
 */
public class MismatchedInputExceptionOriginWithContextResolverTest {

    @RegisterExtension
    static QuarkusExtensionTest test = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClasses(Body.class, Dto.class, ParsingResource.class,
                    ObjectMapperContextResolver.class));

    @Test
    public void mismatchedRequestBodyIsClientError() {
        RestAssured.with().contentType("application/json").body("[1,2,3]").post("/parsing")
                .then().statusCode(400);
    }

    @Test
    public void mismatchedInputFromApplicationCodeIsServerError() {
        RestAssured.with().contentType("application/json").body("{\"name\": \"ok\"}").post("/parsing")
                .then().statusCode(500);
    }

    @Provider
    public static class ObjectMapperContextResolver implements ContextResolver<ObjectMapper> {

        @Override
        public ObjectMapper getContext(Class<?> type) {
            return JsonMapper.builder().build();
        }
    }
}
