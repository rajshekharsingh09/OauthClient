package com.example.oauthclient.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final OAuth2LoginFailureHandler oauth2LoginFailureHandler;
    private final Optional<OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest>> customTokenResponseClient;

    @Autowired(required = false)
    @Qualifier("oauth2RestTemplate")
    private RestTemplate oauth2RestTemplate;

    public SecurityConfig(OAuth2LoginFailureHandler oauth2LoginFailureHandler,
                          Optional<OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest>> customTokenResponseClient) {
        this.oauth2LoginFailureHandler = oauth2LoginFailureHandler;
        this.customTokenResponseClient = customTokenResponseClient;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/error", "/webjars/**", "/css/**", "/js/**").permitAll()
                .anyRequest().authenticated()
            )
            .oauth2Login(oauth2 -> {
                oauth2
                    .loginPage("/login")
                    .defaultSuccessUrl("/user", true)
                    .failureHandler(oauth2LoginFailureHandler);
                customTokenResponseClient.ifPresent(client ->
                    oauth2.tokenEndpoint(t -> t.accessTokenResponseClient(client)));
                oauth2.userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService()));
            })
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
            )
            .formLogin(form -> form
                .loginPage("/login")
            );
        return http.build();
    }

    private OidcUserService oidcUserService() {
        DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
        if (oauth2RestTemplate != null) {
            delegate.setRestOperations(oauth2RestTemplate);
        }
        OidcUserService oidcUserService = new OidcUserService();
        oidcUserService.setOauth2UserService(delegate);
        return oidcUserService;
    }
}
