package com.mannai.itportfolio.abacus.camel;

import org.springframework.stereotype.Component;
import java.time.Instant;

/**
 * TokenBean
 *
 * A simple Spring component to cache an OAuth access token along with its expiry time.
 * Ensures thread-safe access to the token and allows refreshing before actual expiry.
 */
@Component
public class TokenBean {

    // Cached access token
    private String accessToken;

    // Expiry time of the token
    private Instant expiryTime;

    /**
     * Get the current access token if it is valid.
     *
     * @return token if present and not expired, otherwise null
     */
    public synchronized String getAccessToken() {
        // Return null if token is missing or expired
        if (accessToken == null || expiryTime == null || Instant.now().isAfter(expiryTime)) {
            return null;
        }
        return accessToken;
    }

    /**
     * Set the access token and calculate its expiry time.
     *
     * @param token           The new access token
     * @param expiresInSeconds Expiry time in seconds from now
     */
    public synchronized void setAccessToken(String token, int expiresInSeconds) {
        this.accessToken = token;

        // Subtract small buffer (30s) to refresh token slightly earlier than actual expiry
        this.expiryTime = Instant.now().plusSeconds(Math.max(0, expiresInSeconds - 30));
    }
}
