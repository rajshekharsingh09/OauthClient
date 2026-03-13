package com.example.oauthclient.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.endpoint.DefaultAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.web.client.RestTemplate;

/**
 * Registers the OAuth2 token response client used for the authorization code flow.
 * Always wraps the client in {@link NullSafeAuthorizationCodeTokenResponseClient} so that
 * IDPs that omit "additional parameters" (e.g. miniOrange) do not cause an NPE in
 * {@link org.springframework.security.oauth2.client.oidc.authentication.OidcAuthorizationCodeAuthenticationProvider}.
 * When {@code app.oauth2.relax-ssl=true}, the injected {@code oauth2RestTemplate} (from
 * {@link OAuth2SslConfig}) is used for the token request.
 */
@Configuration
public class OAuth2TokenClientConfig {

    @Autowired(required = false)
    @Qualifier("oauth2RestTemplate")
    private RestTemplate oauth2RestTemplate;

    @Bean
    public OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> authorizationCodeTokenResponseClient() {
        DefaultAuthorizationCodeTokenResponseClient client = new DefaultAuthorizationCodeTokenResponseClient();
        if (oauth2RestTemplate != null) {
            client.setRestOperations(oauth2RestTemplate);
        }
        return new NullSafeAuthorizationCodeTokenResponseClient(client);
    }
}
