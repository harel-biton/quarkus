package io.quarkus.resteasy.reactive.jackson.runtime.mappers;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;

/**
 * Maps a request body that does not match the expected type to an HTTP 400 response.
 */
public class RequestBodyMismatchedInputExceptionMapper implements ExceptionMapper<RequestBodyMismatchedInputException> {

    @Override
    public Response toResponse(RequestBodyMismatchedInputException exception) {
        return BuiltinMismatchedInputExceptionMapper.toBadRequestResponse(exception.getCause());
    }
}
