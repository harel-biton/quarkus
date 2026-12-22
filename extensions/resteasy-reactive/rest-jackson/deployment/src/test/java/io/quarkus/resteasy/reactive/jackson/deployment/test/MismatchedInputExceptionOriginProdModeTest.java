package io.quarkus.resteasy.reactive.jackson.deployment.test;

import static org.hamcrest.CoreMatchers.is;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.builder.Version;
import io.quarkus.maven.dependency.Dependency;
import io.quarkus.test.QuarkusProdModeTest;
import io.restassured.RestAssured;
import tools.jackson.databind.ObjectMapper;

/**
 * In prod mode, the 400 response for a request body that does not match has no entity; an application exception mapper
 * for {@link Exception} must not turn it into a server error.
 */
public class MismatchedInputExceptionOriginProdModeTest {

    @RegisterExtension
    static final QuarkusProdModeTest TEST = new QuarkusProdModeTest()
            .withApplicationRoot(jar -> jar.addClasses(Body.class, Dto.class, ParsingResource.class,
                    GenericExceptionMapper.class))
            .setForcedDependencies(List.of(Dependency.of("io.quarkus", "quarkus-rest-jackson", Version.getVersion())))
            .setRun(true);

    @Test
    public void mismatchedRequestBodyIsClientError() {
        RestAssured.with().contentType("application/json").body("[1,2,3]").post("/parsing")
                .then().statusCode(400);
    }

    @Test
    public void mismatchedInputFromApplicationCodeReachesApplicationMapper() {
        RestAssured.with().contentType("application/json").body("{\"name\": \"ok\"}").post("/parsing")
                .then().statusCode(500).body(is("handled by generic mapper"));
    }

    @Path("/parsing")
    public static class ParsingResource {

        @Inject
        ObjectMapper objectMapper;

        @POST
        @Consumes(MediaType.APPLICATION_JSON)
        public String parse(Body body) {
            // the request body is valid, but parsing other data fails
            objectMapper.readValue("[1,2,3]", Dto.class);
            return "ok";
        }
    }

    @Provider
    public static class GenericExceptionMapper implements ExceptionMapper<Exception> {

        @Override
        public Response toResponse(Exception exception) {
            return Response.status(500).entity("handled by generic mapper").build();
        }
    }

    public static class Body {
        public String name;
    }

    public static class Dto {
        public String value;
    }
}
