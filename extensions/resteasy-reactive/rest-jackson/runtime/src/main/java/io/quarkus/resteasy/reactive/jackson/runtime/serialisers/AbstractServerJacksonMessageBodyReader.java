package io.quarkus.resteasy.reactive.jackson.runtime.serialisers;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.util.function.Supplier;

import jakarta.enterprise.inject.Instance;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;

import org.jboss.resteasy.reactive.common.providers.serialisers.AbstractJsonMessageBodyReader;
import org.jboss.resteasy.reactive.common.util.EmptyInputStream;
import org.jboss.resteasy.reactive.server.core.CurrentRequestManager;
import org.jboss.resteasy.reactive.server.core.ResteasyReactiveRequestContext;

import io.quarkus.arc.impl.LazyValue;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.exc.MismatchedInputException;

public abstract class AbstractServerJacksonMessageBodyReader extends AbstractJsonMessageBodyReader {

    private static final String REQUEST_BODY_MISMATCH_PROPERTY = AbstractServerJacksonMessageBodyReader.class.getName()
            + ".requestBodyMismatch";

    protected final LazyValue<ObjectReader> defaultReader;

    // used by Arc
    protected AbstractServerJacksonMessageBodyReader() {
        defaultReader = null;
    }

    public AbstractServerJacksonMessageBodyReader(Instance<ObjectMapper> mapper) {
        this.defaultReader = new LazyValue<>(new Supplier<>() {
            @Override
            public ObjectReader get() {
                return mapper.get().reader();
            }
        });
    }

    @Override
    public Object readFrom(Class<Object> type, Type genericType, Annotation[] annotations, MediaType mediaType,
            MultivaluedMap<String, String> httpHeaders, InputStream entityStream) throws IOException,
            WebApplicationException {
        return doReadFrom(type, genericType, entityStream);
    }

    protected ObjectReader getEffectiveReader() {
        return defaultReader.get();
    }

    /**
     * Records that the given exception was thrown while reading the body of the current request, so that the
     * {@code BuiltinMismatchedInputExceptionMapper} maps it to an HTTP 400 response.
     */
    protected static MismatchedInputException requestBodyMismatch(MismatchedInputException exception) {
        ResteasyReactiveRequestContext context = CurrentRequestManager.get();
        if (context != null) {
            context.setProperty(REQUEST_BODY_MISMATCH_PROPERTY, exception);
        }
        return exception;
    }

    /**
     * Whether the given exception was thrown while reading the body of the current request, rather than by application
     * code.
     */
    public static boolean isRequestBodyMismatch(MismatchedInputException exception) {
        ResteasyReactiveRequestContext context = CurrentRequestManager.get();
        return context != null && context.getProperty(REQUEST_BODY_MISMATCH_PROPERTY) == exception;
    }

    private Object doReadFrom(Class<Object> type, Type genericType, InputStream entityStream) throws IOException {
        if (entityStream instanceof EmptyInputStream) {
            return null;
        }
        ObjectReader reader = getEffectiveReader();
        return reader.forType(reader.getTypeFactory().constructType(genericType != null ? genericType : type))
                .readValue(entityStream);
    }
}
