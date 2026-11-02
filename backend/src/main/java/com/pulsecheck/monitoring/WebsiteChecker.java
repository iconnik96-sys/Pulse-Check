package com.pulsecheck.monitoring;

import com.pulsecheck.entity.MonitorStatus;
import com.pulsecheck.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Optional;

/**
 * Executes HTTP/HTTPS availability checks using Java's built-in HttpClient.
 * Redirects are handled manually so every hop is re-validated against SSRF rules.
 */
@Component
public class WebsiteChecker {

    private static final int MAX_ERROR_LENGTH = 500;

    private final SsrfValidator ssrfValidator;
    private final HttpClient httpClient;
    private final long requestTimeoutMs;
    private final long slowThresholdMs;
    private final int maxRedirects;

    public WebsiteChecker(
            SsrfValidator ssrfValidator,
            @Value("${pulsecheck.monitoring.connect-timeout-ms:5000}") long connectTimeoutMs,
            @Value("${pulsecheck.monitoring.request-timeout-ms:10000}") long requestTimeoutMs,
            @Value("${pulsecheck.monitoring.slow-threshold-ms:2000}") long slowThresholdMs,
            @Value("${pulsecheck.monitoring.max-redirects:5}") int maxRedirects
    ) {
        this.ssrfValidator = ssrfValidator;
        this.requestTimeoutMs = requestTimeoutMs;
        this.slowThresholdMs = slowThresholdMs;
        this.maxRedirects = maxRedirects;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public CheckOutcome check(String targetUrl) {
        long startNanos = System.nanoTime();
        try {
            URI currentUri = ssrfValidator.validateAndParse(targetUrl);
            int redirectsRemaining = maxRedirects;

            while (true) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(currentUri)
                        .timeout(Duration.ofMillis(requestTimeoutMs))
                        .header("User-Agent", "PulseCheck-Monitor/1.0")
                        .GET()
                        .build();

                HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
                int statusCode = response.statusCode();

                if (isRedirect(statusCode)) {
                    if (redirectsRemaining <= 0) {
                        return downOutcome(elapsedMs(startNanos), statusCode, "Too many redirects");
                    }
                    Optional<String> location = response.headers().firstValue("Location");
                    if (location.isEmpty() || location.get().isBlank()) {
                        return downOutcome(elapsedMs(startNanos), statusCode, "Redirect missing Location header");
                    }
                    URI resolvedNext = currentUri.resolve(location.get().trim());
                    currentUri = ssrfValidator.validateAndParse(resolvedNext.toString());
                    redirectsRemaining--;
                    continue;
                }

                int elapsed = elapsedMs(startNanos);
                if (statusCode >= 200 && statusCode < 400) {
                    MonitorStatus status = elapsed > slowThresholdMs ? MonitorStatus.SLOW : MonitorStatus.UP;
                    return new CheckOutcome(status, elapsed, statusCode, null);
                }

                return downOutcome(elapsed, statusCode, "HTTP " + statusCode);
            }
        } catch (BadRequestException ex) {
            return downOutcome(elapsedMs(startNanos), null, "Blocked URL: " + ex.getMessage());
        } catch (HttpTimeoutException ex) {
            return downOutcome(elapsedMs(startNanos), null, "Request timed out");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return downOutcome(elapsedMs(startNanos), null, "Check interrupted");
        } catch (IOException ex) {
            String msg = ex.getMessage() != null && !ex.getMessage().isBlank()
                    ? ex.getMessage()
                    : ex.getClass().getSimpleName();
            return downOutcome(elapsedMs(startNanos), null, "Connection error: " + msg);
        } catch (Exception ex) {
            return downOutcome(elapsedMs(startNanos), null, "Unexpected error: " + ex.getClass().getSimpleName());
        }
    }

    private boolean isRedirect(int statusCode) {
        return statusCode == 301 || statusCode == 302 || statusCode == 303
                || statusCode == 307 || statusCode == 308;
    }

    private int elapsedMs(long startNanos) {
        return (int) ((System.nanoTime() - startNanos) / 1_000_000L);
    }

    private CheckOutcome downOutcome(Integer responseTimeMs, Integer httpStatusCode, String errorMessage) {
        String truncated = errorMessage;
        if (truncated != null && truncated.length() > MAX_ERROR_LENGTH) {
            truncated = truncated.substring(0, MAX_ERROR_LENGTH);
        }
        return new CheckOutcome(MonitorStatus.DOWN, responseTimeMs, httpStatusCode, truncated);
    }
}
