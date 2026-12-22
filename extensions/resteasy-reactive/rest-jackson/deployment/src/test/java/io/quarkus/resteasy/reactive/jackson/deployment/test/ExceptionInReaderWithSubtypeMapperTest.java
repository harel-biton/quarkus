package io.quarkus.resteasy.reactive.jackson.deployment.test;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.restassured.RestAssured;
import tools.jackson.databind.exc.InvalidFormatException;

public class ExceptionInReaderWithSubtypeMapperTest {

    @RegisterExtension
    static QuarkusExtensionTest test = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClasses(FroMage.class, FroMageEndpoint.class,
                    InvalidFormatExceptionMapper.class));

    @Test
    public void test() {
        RestAssured.with().contentType("application/json").body("{\"price\": \"ten\"}").put("/fromage")
                .then().statusCode(422);
    }

    @Provider
    public static class InvalidFormatExceptionMapper implements ExceptionMapper<InvalidFormatException> {
        @Override
        public Response toResponse(InvalidFormatException exception) {
            return Response.status(422).build();
        }
    }
}
