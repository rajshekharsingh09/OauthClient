package com.example.oauthclient.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class UserController {

    @GetMapping("/user")
    public String user(Model model, @AuthenticationPrincipal OidcUser user) {
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("name", user.getFullName() != null ? user.getFullName() : user.getPreferredUsername());
        model.addAttribute("email", user.getEmail());
        model.addAttribute("subject", user.getSubject());
        model.addAttribute("idToken", user.getIdToken().getTokenValue());
        model.addAttribute("claims", formatClaims(user.getClaims()));
        return "user";
    }

    private String formatClaims(Map<String, Object> claims) {
        return claims.entrySet().stream()
            .map(e -> e.getKey() + " = " + (e.getValue() != null ? e.getValue() : ""))
            .collect(Collectors.joining("\n"));
    }
}
