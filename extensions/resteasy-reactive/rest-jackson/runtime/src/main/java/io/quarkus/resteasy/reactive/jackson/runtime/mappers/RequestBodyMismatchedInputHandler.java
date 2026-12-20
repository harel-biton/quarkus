package io.quarkus.resteasy.reactive.jackson.runtime.mappers;

import java.util.Map;

import jakarta.ws.rs.WebApplicationException;

import org.jboss.resteasy.reactive.server.core.CurrentRequestManager;
import org.jboss.resteasy.reactive.server.core.ResteasyReactiveRequestContext;
import org.jboss.resteasy.reactive.server.core.RuntimeExceptionMapper;
import org.jboss.resteasy.reactive.server.mapping.RuntimeResource;

import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Decides what the Jackson message body readers throw when a request body does not match the expected type.
 * <p>
 * A {@link MismatchedInputException} is not mapped globally, because application code can throw it too, for instance
 * when it parses data from another system; that is a server error, not a client one. Instead, the readers turn the
 * exceptions they throw themselves into an HTTP 400 response, unless the application handles them with its own
 * exception mapper or has turned off the built-in handling.
 */
public final class RequestBodyMismatchedInputHandler {

    private static volatile boolean builtinHandlingEnabled = true;

    private RequestBodyMismatchedInputHandler() {
    }

    public static void setBuiltinHandlingEnabled(boolean enabled) {
        builtinHandlingEnabled = enabled;
    }

    /**
     * Returns the exception a reader should throw for a {@link MismatchedInputException} raised while reading the
     * request body.
     */
    public static RuntimeException forRequestBody(MismatchedInputException exception) {
        if (!builtinHandlingEnabled || hasApplicationMapper(exception)) {
            // the application handles it, as it did when this was a global exception mapper
            return exception;
        }
        return new WebApplicationException(exception,
                BuiltinMismatchedInputExceptionMapper.toBadRequestResponse(exception));
    }

    /**
     * Whether an exception mapper would have been chosen over the former global mapper for
     * {@code MismatchedInputException}: any class-level mapper of the resource class that matches the exception, or a
     * global mapper for {@code MismatchedInputException} or one of its subtypes.
     */
    private static boolean hasApplicationMapper(MismatchedInputException exception) {
        ResteasyReactiveRequestContext context = CurrentRequestManager.get();
        RuntimeResource target = context != null ? context.getTarget() : null;
        if (target != null) {
            Map<Class<? extends Throwable>, ?> classMappers = target.getClassExceptionMappers();
            if (classMappers != null && !classMappers.isEmpty()) {
                for (Class<?> type = exception.getClass(); type != null; type = type.getSuperclass()) {
                    if (classMappers.containsKey(type)) {
                        return true;
                    }
                }
            }
        }
        Map<Class<? extends Throwable>, ?> globalMappers = RuntimeExceptionMapper.getMappers();
        if (globalMappers != null) {
            for (Class<?> type = exception.getClass(); MismatchedInputException.class.isAssignableFrom(type); type = type
                    .getSuperclass()) {
                if (globalMappers.containsKey(type)) {
                    return true;
                }
            }
        }
        return false;
    }
}
