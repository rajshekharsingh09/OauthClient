package com.example.oauthclient.config;

import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;

import java.util.Collections;

/**
 * Wraps a delegate token response client and ensures the returned
 * {@link OAuth2AccessTokenResponse#getAdditionalParameters()} is never null.
 * Some IDPs omit extra parameters, which causes an NPE in
 * {@link org.springframework.security.oauth2.client.oidc.authentication.OidcAuthorizationCodeAuthenticationProvider}.
 */
public class NullSafeAuthorizationCodeTokenResponseClient implements OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> {

    private final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> delegate;

    public NullSafeAuthorizationCodeTokenResponseClient(OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> delegate) {
        this.delegate = delegate;
    }

    @Override
    public OAuth2AccessTokenResponse getTokenResponse(OAuth2AuthorizationCodeGrantRequest authorizationCodeGrantRequest) {
        OAuth2AccessTokenResponse response = delegate.getTokenResponse(authorizationCodeGrantRequest);
        if (response.getAdditionalParameters() != null) {
            return response;
        }
        // OidcAuthorizationCodeAuthenticationProvider NPEs on null additionalParameters - never return that
        if (response.getAccessToken() == null) {
            throw new IllegalStateException(
                "Token response from IDP has null access_token and null additional parameters. " +
                "Check that the token endpoint returns standard JSON with 'access_token' and 'token_type'. " +
                "If using miniOrange, ensure client authentication (client_secret_post vs client_secret_basic) matches the app.");
        }
        return OAuth2AccessTokenResponse.withResponse(response)
            .additionalParameters(Collections.emptyMap())
            .build();
    }
}
