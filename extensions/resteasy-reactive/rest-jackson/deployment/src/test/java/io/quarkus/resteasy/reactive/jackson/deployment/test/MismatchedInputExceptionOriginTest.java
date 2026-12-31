package io.quarkus.resteasy.reactive.jackson.deployment.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.is;

import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.MessageBodyReader;
import jakarta.ws.rs.ext.Provider;

import org.jboss.resteasy.reactive.PartType;
import org.jboss.resteasy.reactive.RestForm;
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
                    ResourceWithClassLevelMapper.class, ResourceWithClassLevelGenericMapper.class,
                    CustomReaderResource.class, CustomJsonReader.class, MultipartResource.class, Form.class))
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

    @Test
    public void mismatchedRequestBodyReadByCustomReaderIsClientError() {
        RestAssured.with().contentType(CustomJsonReader.MEDIA_TYPE).body("[1,2,3]".getBytes(StandardCharsets.UTF_8))
                .post("/custom-reader")
                .then().statusCode(400);
    }

    @Test
    public void mismatchedMultipartPartIsClientError() {
        RestAssured.with().multiPart("body", "[1,2,3]", MediaType.APPLICATION_JSON).post("/multipart")
                .then().statusCode(400);
    }

    @Path("/custom-reader")
    public static class CustomReaderResource {

        @POST
        @Consumes(CustomJsonReader.MEDIA_TYPE)
        public String read(Body body) {
            return "ok";
        }
    }

    @Provider
    @Consumes(CustomJsonReader.MEDIA_TYPE)
    public static class CustomJsonReader implements MessageBodyReader<Body> {

        static final String MEDIA_TYPE = "application/x-custom-json";

        @Inject
        ObjectMapper objectMapper;

        @Override
        public boolean isReadable(Class<?> type, Type genericType, Annotation[] annotations, MediaType mediaType) {
            return type == Body.class;
        }

        @Override
        public Body readFrom(Class<Body> type, Type genericType, Annotation[] annotations, MediaType mediaType,
                MultivaluedMap<String, String> httpHeaders, InputStream entityStream) {
            return objectMapper.readValue(entityStream, Body.class);
        }
    }

    @Path("/multipart")
    public static class MultipartResource {

        @POST
        @Consumes(MediaType.MULTIPART_FORM_DATA)
        public String read(Form form) {
            return "ok";
        }
    }

    public static class Form {

        @RestForm
        @PartType(MediaType.APPLICATION_JSON)
        public Body body;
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
