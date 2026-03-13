package com.example.oauthclient.config;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenValidator;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestTemplate;

/**
 * Replaces the default {@link org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory}
 * so that JWK Set fetching uses the SSL-relaxed {@code oauth2RestTemplate}.
 * Active only when {@code app.oauth2.relax-ssl=true}.
 */
@Configuration
@ConditionalOnProperty(name = "app.oauth2.relax-ssl", havingValue = "true")
public class OidcJwtDecoderConfig {

    @Autowired
    @Qualifier("oauth2RestTemplate")
    private RestTemplate oauth2RestTemplate;

    @Bean
    public JwtDecoderFactory<ClientRegistration> idTokenDecoderFactory() {
        return new SslRelaxedIdTokenDecoderFactory();
    }

    private class SslRelaxedIdTokenDecoderFactory implements JwtDecoderFactory<ClientRegistration> {
        private final Map<String, JwtDecoder> decoders = new ConcurrentHashMap<>();

        @Override
        public JwtDecoder createDecoder(ClientRegistration clientRegistration) {
            return decoders.computeIfAbsent(clientRegistration.getRegistrationId(), key -> {
                String jwkSetUri = clientRegistration.getProviderDetails().getJwkSetUri();
                NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
                        .jwsAlgorithm(SignatureAlgorithm.RS256)
                        .restOperations(oauth2RestTemplate)
                        .build();
                OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                        new JwtTimestampValidator(),
                        new OidcIdTokenValidator(clientRegistration)
                );
                decoder.setJwtValidator(validator);
                return decoder;
            });
        }
    }
}
