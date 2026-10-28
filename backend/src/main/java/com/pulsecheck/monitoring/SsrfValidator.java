package com.pulsecheck.monitoring;

import com.pulsecheck.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * Validates user-supplied URLs against SSRF (Server-Side Request Forgery).
 * Checks scheme, hostname, and all DNS-resolved IP addresses so internal
 * networks, loopback interfaces, and cloud metadata endpoints cannot be probed.
 */
@Component
public class SsrfValidator {

    public URI validateAndParse(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException("Monitor URL is required.");
        }

        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException ex) {
            throw new BadRequestException("Invalid URL format.");
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new BadRequestException("URL must start with http:// or https://.");
        }
        String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
        if (!normalizedScheme.equals("http") && !normalizedScheme.equals("https")) {
            throw new BadRequestException("Only http and https URLs are supported.");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException("URL must include a valid hostname.");
        }

        if (isBlockedHostname(host)) {
            throw new BadRequestException("Monitoring internal or localhost addresses is not allowed.");
        }

        InetAddress[] addresses = resolveHost(host);
        for (InetAddress address : addresses) {
            if (isProhibitedIp(address)) {
                throw new BadRequestException("URL resolves to a prohibited private or internal IP address.");
            }
        }

        return uri;
    }

    protected InetAddress[] resolveHost(String host) {
        try {
            return InetAddress.getAllByName(host);
        } catch (UnknownHostException ex) {
            throw new BadRequestException("Could not resolve hostname: " + host);
        }
    }

    private boolean isBlockedHostname(String host) {
        String lower = host.toLowerCase(Locale.ROOT);
        return lower.equals("localhost")
                || lower.endsWith(".localhost")
                || lower.endsWith(".local")
                || lower.endsWith(".internal")
                || lower.equals("metadata.google.internal");
    }

    private boolean isProhibitedIp(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int first = bytes[0] & 0xFF;
            int second = bytes[1] & 0xFF;
            // Carrier-grade NAT 100.64.0.0/10
            if (first == 100 && second >= 64 && second <= 127) {
                return true;
            }
            // "This" network 0.0.0.0/8
            if (first == 0) {
                return true;
            }
        }

        if (address instanceof Inet6Address) {
            int firstByte = bytes[0] & 0xFF;
            // Unique local IPv6 addresses (fc00::/7)
            if ((firstByte & 0xFE) == 0xFC) {
                return true;
            }
        }

        return false;
    }
}
