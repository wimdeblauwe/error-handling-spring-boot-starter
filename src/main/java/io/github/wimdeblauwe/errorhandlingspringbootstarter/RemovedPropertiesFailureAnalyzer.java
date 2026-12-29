package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

class RemovedPropertiesFailureAnalyzer extends AbstractFailureAnalyzer<RemovedPropertiesException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, RemovedPropertiesException cause) {
        return new FailureAnalysis(cause.getMessage(), "Update your configuration as described above.", cause);
    }
}
