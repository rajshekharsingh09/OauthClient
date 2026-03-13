package com.example.oauthclient.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Logs OAuth2 failure cause and stores message in session so the login page can display it.
 */
@Component
public class OAuth2LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginFailureHandler.class);

    public static final String SESSION_OAUTH_ERROR = "oauth2LoginError";

    public OAuth2LoginFailureHandler() {
        super("/login?error");
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        String message = exception.getMessage();
        if (exception instanceof OAuth2AuthenticationException oauthEx) {
            var err = oauthEx.getError();
            message = err.getErrorCode() + (err.getDescription() != null ? ": " + err.getDescription() : "");
            if (oauthEx.getCause() != null) {
                message += " (cause: " + oauthEx.getCause().getMessage() + ")";
                log.warn("OAuth2 login failed: {} -> {}", err, oauthEx.getCause().getMessage(), oauthEx.getCause());
            } else {
                log.warn("OAuth2 login failed: {}", err);
            }
        } else {
            log.warn("Login failed", exception);
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(SESSION_OAUTH_ERROR, message);
        }
        super.onAuthenticationFailure(request, response, exception);
    }
}
