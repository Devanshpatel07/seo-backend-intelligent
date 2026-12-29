
package com.seointelligence.seo_backend.service;

import org.springframework.stereotype.Component;

import java.net.*;
import java.util.Locale;

@Component
public class UrlSecurityValidator {

    public URI validate(String input) {

        try {

            if (input == null || input.isBlank()) {
                throw new IllegalArgumentException(
                        "Website URL cannot be empty"
                );
            }

            URI uri = URI.create(input.trim()).normalize();

            String scheme = uri.getScheme();

            // 1. Allow only HTTP and HTTPS
            if (scheme == null ||
                    !(scheme.equalsIgnoreCase("http")
                            || scheme.equalsIgnoreCase("https"))) {

                throw new IllegalArgumentException(
                        "Only HTTP and HTTPS URLs are allowed"
                );
            }

            // 2. Reject username and password
            if (uri.getUserInfo() != null) {
                throw new IllegalArgumentException(
                        "URLs containing usernames or passwords are not allowed"
                );
            }

            // 3. Validate hostname
            String host = uri.getHost();

            if (host == null || host.isBlank()) {
                throw new IllegalArgumentException(
                        "Invalid website hostname"
                );
            }

            host = IDN.toASCII(host).toLowerCase(Locale.ROOT);

            // 4. Reject private hostnames
            if (host.equals("localhost")
                    || host.endsWith(".localhost")
                    || host.endsWith(".local")
                    || host.endsWith(".internal")) {

                throw new IllegalArgumentException(
                        "Private hostnames are not allowed"
                );
            }

            // 5. Validate port
            int port = uri.getPort();

            if (port != -1 && port != 80 && port != 443) {
                throw new IllegalArgumentException(
                        "Only standard HTTP and HTTPS ports are allowed"
                );
            }

            // 6. Resolve hostname
            InetAddress[] addresses =
                    InetAddress.getAllByName(host);

            if (addresses.length == 0) {
                throw new IllegalArgumentException(
                        "Website hostname could not be resolved"
                );
            }

            // 7. Check every resolved IP
            for (InetAddress address : addresses) {

                if (isPrivateOrReserved(address)) {
                    throw new IllegalArgumentException(
                            "Website resolves to a private or reserved IP address"
                    );
                }
            }

            // 8. Return clean URI
            return new URI(
                    scheme.toLowerCase(Locale.ROOT),
                    null,
                    host,
                    port,
                    uri.getPath() == null || uri.getPath().isEmpty()
                            ? "/"
                            : uri.getPath(),
                    uri.getQuery(),
                    null
            );

        } catch (UnknownHostException exception) {

            throw new IllegalArgumentException(
                    "Website hostname could not be resolved"
            );

        } catch (IllegalArgumentException exception) {

            throw exception;

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Invalid website URL"
            );
        }
    }

    // Check private and reserved IP addresses
    private boolean isPrivateOrReserved(InetAddress address) {

        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {

            return true;
        }

        byte[] bytes = address.getAddress();

        // IPv4 validation
        if (address instanceof Inet4Address) {

            int a = bytes[0] & 0xff;
            int b = bytes[1] & 0xff;
            int c = bytes[2] & 0xff;

            return a == 0
                    || a == 10
                    || a == 127
                    || (a == 100 && b >= 64 && b <= 127)
                    || (a == 169 && b == 254)
                    || (a == 172 && b >= 16 && b <= 31)
                    || (a == 192 && b == 168)
                    || (a == 192 && b == 0)
                    || (a == 192 && b == 88 && c == 99)
                    || (a == 198 && (b == 18 || b == 19))
                    || (a == 198 && b == 51 && c == 100)
                    || (a == 203 && b == 0 && c == 113)
                    || a >= 224;
        }

        // IPv6 validation
        if (address instanceof Inet6Address) {

            // Unique local addresses
            if ((bytes[0] & 0xfe) == 0xfc) {
                return true;
            }

            // IPv6 documentation range
            return (bytes[0] & 0xff) == 0x20
                    && (bytes[1] & 0xff) == 0x01
                    && (bytes[2] & 0xff) == 0x0d
                    && (bytes[3] & 0xff) == 0xb8;
        }

        return true;
    }
}
