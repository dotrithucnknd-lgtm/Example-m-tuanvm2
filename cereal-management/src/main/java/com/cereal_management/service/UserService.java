package com.cereal_management.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.cereal_management.model.User;

@Service
public class UserService {

    private final Map<String, User> users = new ConcurrentHashMap<>();

    public UserService() {
        // Default user for testing
        users.put("admin", new User("admin", "password", "admin@example.com"));
        users.put("minh", new User("minh", "1234", "minh@example.com"));
    }

    public User findByUsername(String username) {
        return users.get(username);
    }

    public User findByEmail(String email) {
        return users.values().stream()
                .filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(email))
                .findFirst().orElse(null);
    }

    public boolean authenticate(String username, String password) {
        User u = users.get(username);
        if (u == null) return false;
        return u.getPassword().equals(password);
    }

    public boolean changePassword(String username, String oldPassword, String newPassword) {
        User u = users.get(username);
        if (u == null) return false;
        if (!u.getPassword().equals(oldPassword)) return false;
        u.setPassword(newPassword);
        return true;
    }

}
