package tn.vulntrack.report_service.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import tn.vulntrack.report_service.exception.VulnerabilityServiceUnavailableException;

@Configuration
public class ResilienceConfig {

    @Bean
    public CircuitBreaker vulnerabilityCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .recordExceptions(VulnerabilityServiceUnavailableException.class)
                .build();

        return CircuitBreaker.of("vulnerability-service", config);
    }

    @Bean
    public Retry vulnerabilityRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)
                .intervalFunction(IntervalFunction.ofExponentialBackoff(Duration.ofSeconds(1), 2.0))
                .retryExceptions(VulnerabilityServiceUnavailableException.class)
                .build();

        return Retry.of("vulnerability-service", config);
    }
}