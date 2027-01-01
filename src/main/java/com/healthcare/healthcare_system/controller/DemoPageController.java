package com.healthcare.healthcare_system.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Profile("demo")
public class DemoPageController {
    // BrowserRouter needs the app shell when a dashboard is refreshed directly.
    @GetMapping({"/login", "/register", "/admin-dashboard", "/doctor-dashboard", "/citizen-dashboard"})
    public String showPage() {
        return "forward:/index.html";
    }
}
