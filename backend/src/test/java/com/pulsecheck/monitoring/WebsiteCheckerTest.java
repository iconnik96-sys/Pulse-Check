package com.pulsecheck.monitoring;

import com.pulsecheck.entity.MonitorStatus;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class WebsiteCheckerTest {

    private static HttpServer server;
    private static String baseUrl;

    // Test-only validator that permits localhost HttpServer while keeping scheme checks
    private static final SsrfValidator LOCAL_TEST_VALIDATOR = new SsrfValidator() {
        @Override
        public URI validateAndParse(String rawUrl) {
            return URI.create(rawUrl);
        }
    };

    @BeforeAll
    static void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/ok", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });

        server.createContext("/slow", exchange -> {
            try {
                Thread.sleep(150);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });

        server.createContext("/timeout", exchange -> {
            try {
                Thread.sleep(400);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });

        server.createContext("/error", exchange -> {
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });

        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "/ok");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });

        server.createContext("/loop", exchange -> {
            exchange.getResponseHeaders().add("Location", "/loop");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });

        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void returnsUpForFast200Response() {
        WebsiteChecker checker = new WebsiteChecker(LOCAL_TEST_VALIDATOR, 2000, 2000, 1000, 3);
        CheckOutcome outcome = checker.check(baseUrl + "/ok");

        assertThat(outcome.status()).isEqualTo(MonitorStatus.UP);
        assertThat(outcome.httpStatusCode()).isEqualTo(200);
        assertThat(outcome.responseTimeMs()).isNotNull();
        assertThat(outcome.errorMessage()).isNull();
    }

    @Test
    void returnsSlowWhenExceedingThreshold() {
        WebsiteChecker checker = new WebsiteChecker(LOCAL_TEST_VALIDATOR, 2000, 2000, 50, 3);
        CheckOutcome outcome = checker.check(baseUrl + "/slow");

        assertThat(outcome.status()).isEqualTo(MonitorStatus.SLOW);
        assertThat(outcome.httpStatusCode()).isEqualTo(200);
        assertThat(outcome.responseTimeMs()).isGreaterThan(50);
    }

    @Test
    void returnsDownFor500Error() {
        WebsiteChecker checker = new WebsiteChecker(LOCAL_TEST_VALIDATOR, 2000, 2000, 1000, 3);
        CheckOutcome outcome = checker.check(baseUrl + "/error");

        assertThat(outcome.status()).isEqualTo(MonitorStatus.DOWN);
        assertThat(outcome.httpStatusCode()).isEqualTo(500);
        assertThat(outcome.errorMessage()).isEqualTo("HTTP 500");
    }

    @Test
    void returnsDownOnTimeout() {
        WebsiteChecker checker = new WebsiteChecker(LOCAL_TEST_VALIDATOR, 1000, 100, 1000, 3);
        CheckOutcome outcome = checker.check(baseUrl + "/timeout");

        assertThat(outcome.status()).isEqualTo(MonitorStatus.DOWN);
        assertThat(outcome.errorMessage()).contains("timed out");
    }

    @Test
    void followsSafeRedirectAndStopsRedirectLoops() {
        WebsiteChecker checker = new WebsiteChecker(LOCAL_TEST_VALIDATOR, 2000, 2000, 1000, 2);

        CheckOutcome okRedirect = checker.check(baseUrl + "/redirect");
        assertThat(okRedirect.status()).isEqualTo(MonitorStatus.UP);
        assertThat(okRedirect.httpStatusCode()).isEqualTo(200);

        CheckOutcome loopRedirect = checker.check(baseUrl + "/loop");
        assertThat(loopRedirect.status()).isEqualTo(MonitorStatus.DOWN);
        assertThat(loopRedirect.errorMessage()).isEqualTo("Too many redirects");
    }

    @Test
    void blocksLocalhostWhenUsingRealSsrfValidator() {
        WebsiteChecker realChecker = new WebsiteChecker(new SsrfValidator(), 2000, 2000, 1000, 3);
        CheckOutcome outcome = realChecker.check(baseUrl + "/ok");

        assertThat(outcome.status()).isEqualTo(MonitorStatus.DOWN);
        assertThat(outcome.errorMessage()).startsWith("Blocked URL:");
    }
}
