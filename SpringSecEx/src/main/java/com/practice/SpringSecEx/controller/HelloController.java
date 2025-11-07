package com.practice.SpringSecEx.controller;


import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


public class HelloController {

    @GetMapping("/csrf-token")
    public Object greet(HttpServletRequest request) {
        return request.getAttribute("_csrf");
       // return request.getRequestedSessionId();
    }
}


