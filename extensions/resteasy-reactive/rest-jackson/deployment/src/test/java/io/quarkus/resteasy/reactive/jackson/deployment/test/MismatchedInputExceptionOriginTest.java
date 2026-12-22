package io.quarkus.resteasy.reactive.jackson.deployment.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.is;

import java.util.logging.Level;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.restassured.RestAssured;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Only a request body that does not match the expected type is a client error: a {@link MismatchedInputException}
 * thrown by application code is a server error.
 */
public class MismatchedInputExceptionOriginTest {

    @RegisterExtension
    static QuarkusExtensionTest test = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClasses(Body.class, Dto.class, ParsingResource.class,
                    ResourceWithClassLevelMapper.class, ResourceWithClassLevelGenericMapper.class))
            // only the exception thrown by application code is logged as an error
            .setLogRecordPredicate(record -> record.getLevel().intValue() >= Level.SEVERE.intValue())
            .assertLogRecords(records -> assertThat(records).singleElement()
                    // the exception class is loaded by the application class loader, so compare by name
                    .satisfies(record -> assertThat(record.getThrown().getClass().getName())
                            .isEqualTo(MismatchedInputException.class.getName())));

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

    @Test
    public void classLevelMapperStillHandlesMismatchedRequestBody() {
        RestAssured.with().contentType("application/json").body("[1,2,3]").post("/class-level-mapper")
                .then().statusCode(418).body(is("handled by class-level mapper"));
    }

    @Test
    public void classLevelGenericMapperStillHandlesMismatchedRequestBody() {
        RestAssured.with().contentType("application/json").body("[1,2,3]").post("/class-level-generic-mapper")
                .then().statusCode(503).body(is("handled by class-level generic mapper"));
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

    @Path("/class-level-mapper")
    public static class ResourceWithClassLevelMapper {

        @POST
        @Consumes(MediaType.APPLICATION_JSON)
        public String read(Body body) {
            return "ok";
        }

        @ServerExceptionMapper
        public Response map(MismatchedInputException exception) {
            return Response.status(418).entity("handled by class-level mapper").build();
        }
    }

    @Path("/class-level-generic-mapper")
    public static class ResourceWithClassLevelGenericMapper {

        @POST
        @Consumes(MediaType.APPLICATION_JSON)
        public String read(Body body) {
            return "ok";
        }

        @ServerExceptionMapper
        public Response map(Exception exception) {
            return Response.status(503).entity("handled by class-level generic mapper").build();
        }
    }

    public static class Body {
        public String name;
    }

    public static class Dto {
        public String value;
    }
}
