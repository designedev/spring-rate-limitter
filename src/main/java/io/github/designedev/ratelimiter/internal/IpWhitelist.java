package io.github.designedev.ratelimiter.internal;

import io.github.designedev.ratelimiter.exception.RateLimitConfigurationException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.util.StringUtils;

final class IpWhitelist {

    private final List<IpSubnet> entries;

    private IpWhitelist(List<IpSubnet> entries) {
        this.entries = entries;
    }

    static IpWhitelist from(List<String> configuredEntries) {
        if (configuredEntries == null || configuredEntries.isEmpty()) {
            return new IpWhitelist(List.of());
        }

        List<IpSubnet> entries = new ArrayList<>();
        for (String configuredEntry : configuredEntries) {
            if (!StringUtils.hasText(configuredEntry)) {
                throw new RateLimitConfigurationException("ratelimiter.whitelist entries must not be blank");
            }
            entries.add(IpSubnet.parse(configuredEntry.trim()));
        }
        return new IpWhitelist(Collections.unmodifiableList(entries));
    }

    boolean matches(String candidateIp) {
        if (entries.isEmpty() || !StringUtils.hasText(candidateIp)) {
            return false;
        }

        InetAddress candidateAddress;
        try {
            candidateAddress = InetAddress.getByName(candidateIp.trim());
        } catch (UnknownHostException ignored) {
            return false;
        }

        for (IpSubnet entry : entries) {
            if (entry.matches(candidateAddress)) {
                return true;
            }
        }
        return false;
    }

    private record IpSubnet(byte[] addressBytes, int prefixLength, String source) {

        private static IpSubnet parse(String source) {
            String[] parts = source.split("/", 2);

            InetAddress parsedAddress;
            try {
                parsedAddress = InetAddress.getByName(parts[0]);
            } catch (UnknownHostException ex) {
                throw new RateLimitConfigurationException("Invalid whitelist IP or CIDR entry: " + source, ex);
            }

            byte[] addressBytes = parsedAddress.getAddress();
            int maxPrefixLength = addressBytes.length * 8;
            int prefixLength = maxPrefixLength;

            if (parts.length == 2) {
                try {
                    prefixLength = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ex) {
                    throw new RateLimitConfigurationException("Invalid whitelist CIDR prefix in entry: " + source, ex);
                }
            }

            if (prefixLength < 0 || prefixLength > maxPrefixLength) {
                throw new RateLimitConfigurationException(
                        "Whitelist CIDR prefix out of range for entry: " + source
                );
            }

            return new IpSubnet(addressBytes, prefixLength, source);
        }

        private boolean matches(InetAddress candidateAddress) {
            byte[] candidateBytes = candidateAddress.getAddress();
            if (candidateBytes.length != addressBytes.length) {
                return false;
            }

            int fullBytes = prefixLength / 8;
            int remainderBits = prefixLength % 8;

            for (int i = 0; i < fullBytes; i++) {
                if (candidateBytes[i] != addressBytes[i]) {
                    return false;
                }
            }

            if (remainderBits == 0) {
                return true;
            }

            int mask = 0xFF << (8 - remainderBits);
            return (candidateBytes[fullBytes] & mask) == (addressBytes[fullBytes] & mask);
        }
    }
}
