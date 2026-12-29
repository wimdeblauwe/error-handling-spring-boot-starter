package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

class RemovedPropertiesFailureAnalyzer extends AbstractFailureAnalyzer<RemovedPropertiesException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, RemovedPropertiesException cause) {
        String action = "Update your configuration as described above. Other things changed too, see %s"
                .formatted(getMigrationGuideUrl(getClass().getPackage().getImplementationVersion()));
        return new FailureAnalysis(cause.getMessage(), action, cause);
    }

    /**
     * The docs of the exact version, because <code>current</code> does not have the guide as long as version 6 is only
     * available as a release candidate.
     *
     * @param version the version of the library, or null if it is not known, for example in a native image
     */
    static String getMigrationGuideUrl(@Nullable String version) {
        return "https://wimdeblauwe.github.io/error-handling-spring-boot-starter/%s/migrate-to-6/"
                .formatted(version != null ? version : "current");
    }
}
