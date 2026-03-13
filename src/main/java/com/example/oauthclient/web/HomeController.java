package com.example.oauthclient.web;

import com.example.oauthclient.config.OAuth2LoginFailureHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/login")
    public String login(Model model, HttpSession session) {
        Object error = session.getAttribute(OAuth2LoginFailureHandler.SESSION_OAUTH_ERROR);
        if (error != null) {
            model.addAttribute("loginError", error);
            session.removeAttribute(OAuth2LoginFailureHandler.SESSION_OAUTH_ERROR);
        }
        return "login";
    }
}
