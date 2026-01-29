package com.cereal_management.controller;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

@Component
public class SessionConfig implements HttpSessionListener {

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        // 5 phút = 300 giây
        se.getSession().setMaxInactiveInterval(300);
    }
}
