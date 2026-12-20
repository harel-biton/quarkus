package io.quarkus.resteasy.reactive.jackson.runtime.mappers;

import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Internal exception thrown by the Jackson message body readers when the request body does not match the expected
 * type. It is mapped to an HTTP 400 response by {@link RequestBodyMismatchedInputExceptionMapper}.
 * <p>
 * Using a dedicated type, rather than {@code MismatchedInputException} itself, keeps a {@code MismatchedInputException}
 * thrown by application code out of the built-in handling.
 */
public final class RequestBodyMismatchedInputException extends RuntimeException {

    public RequestBodyMismatchedInputException(MismatchedInputException cause) {
        super(cause.getMessage(), cause, false, false);
    }

    @Override
    public synchronized MismatchedInputException getCause() {
        return (MismatchedInputException) super.getCause();
    }
}
