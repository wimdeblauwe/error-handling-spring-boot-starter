package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import java.util.List;

/**
 * Runs the {@link RemoteErrorCustomizer} beans.
 */
class RemoteErrorApiExceptionHandler extends TypedApiExceptionHandler<Throwable> {
    private final RemoteErrorReader reader;
    private final List<RemoteErrorCustomizer> customizers;

    RemoteErrorApiExceptionHandler(RemoteErrorReader reader, List<RemoteErrorCustomizer> customizers) {
        super(Throwable.class);
        this.reader = reader;
        this.customizers = customizers;
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        return !customizers.isEmpty() && reader.read(context.exception()).isPresent();
    }

    @Override
    protected void customize(ApiErrorResponse.Builder response, Throwable exception) {
        reader.read(exception)
              .ifPresent(remoteError -> customizers.forEach(customizer -> customizer.customize(response, remoteError)));
    }
}
