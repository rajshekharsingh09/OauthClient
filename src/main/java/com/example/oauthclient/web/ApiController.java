package com.example.oauthclient.web;

import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Simple API for testing SSO – returns current user info as JSON.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    @GetMapping(value = "/me", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> me(@AuthenticationPrincipal OidcUser user) {
        Map<String, Object> body = new HashMap<>();
        if (user == null) {
            body.put("authenticated", false);
            body.put("message", "Not logged in");
            return body;
        }
        body.put("authenticated", true);
        body.put("name", user.getFullName());
        body.put("email", user.getEmail());
        body.put("subject", user.getSubject());
        body.put("preferredUsername", user.getPreferredUsername());
        body.put("claims", user.getClaims());
        return body;
    }
}
