package in.agriconnect.validation;

import java.net.URI;

public final class OriginValidator {
    private OriginValidator() {}

    public static boolean isValid(String value) {
        try {
            URI uri = URI.create(value);
            return ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                    && uri.getHost() != null && uri.getUserInfo() == null
                    && uri.getPort() <= 65535 && uri.getPath().isEmpty()
                    && uri.getQuery() == null && uri.getFragment() == null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
