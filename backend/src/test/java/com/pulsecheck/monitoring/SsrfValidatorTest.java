package com.pulsecheck.monitoring;

import com.pulsecheck.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SsrfValidatorTest {

    private final SsrfValidator validator = new SsrfValidator();

    @Test
    void allowsPublicHttpAndHttpsUrls() {
        URI uri = validator.validateAndParse("https://93.184.216.34/status");
        assertThat(uri.getScheme()).isEqualTo("https");
        assertThat(uri.getHost()).isEqualTo("93.184.216.34");
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertThatThrownBy(() -> validator.validateAndParse("ftp://93.184.216.34/file"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndParse("file:///etc/passwd"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsLocalhostAndInternalHostnames() {
        assertThatThrownBy(() -> validator.validateAndParse("http://localhost:8080"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndParse("http://app.localhost/api"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndParse("http://metadata.google.internal/computeMetadata/v1/"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsPrivateLoopbackLinkLocalAndMetadataIps() {
        String[] prohibited = {
                "http://127.0.0.1:8080",
                "http://10.0.0.1",
                "http://172.16.0.1",
                "http://192.168.1.1",
                "http://169.254.169.254/latest/meta-data/",
                "http://100.64.0.1",
                "http://[::1]:8080",
                "http://[fc00::1]"
        };

        for (String url : prohibited) {
            assertThatThrownBy(() -> validator.validateAndParse(url))
                    .as("Expected SSRF rejection for %s", url)
                    .isInstanceOf(BadRequestException.class);
        }
    }

    @Test
    void rejectsHostnameThatResolvesToPrivateIp() {
        SsrfValidator mockedDnsValidator = new SsrfValidator() {
            @Override
            protected InetAddress[] resolveHost(String host) {
                try {
                    return new InetAddress[]{InetAddress.getByName("10.1.2.3")};
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };

        assertThatThrownBy(() -> mockedDnsValidator.validateAndParse("https://rebind.example.com"))
                .isInstanceOf(BadRequestException.class);
    }
}
