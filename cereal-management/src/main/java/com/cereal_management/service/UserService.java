package com.cereal_management.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.cereal_management.model.User;
import com.cereal_management.repository.UserRepository;

@Service
public class UserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    //FOR TESTING ONLY - IN MEMORY STORE
    // private final Map<String, User> users = new ConcurrentHashMap<>();
    // public UserService() {
    //     // Default user for testing
    //     users.put("admin", new User("admin", "password", "admin@example.com"));
    //     users.put("minh", new User("minh", "1234", "minh@example.com"));
    // }
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    public boolean authenticate(String username, String password) {
        User u = userRepository.findByUsername(username).orElse(null);
        if (u == null) {
            return false;
        }
        return passwordEncoder.matches(password, u.getPassword());
    }

    public boolean changePassword(String username, String oldPassword, String newPassword) {
        User u = userRepository.findByUsername(username).orElse(null);
        if (u == null) {
            return false;
        }
        if (!passwordEncoder.matches(oldPassword, u.getPassword())) {
            return false;
        }
        u.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(u);
        return true;
    }

    public boolean register(String username, String password, String email) {
<<<<<<< HEAD
        if (username == null || username.isBlank()) return false;
        if (userRepository.findByUsername(username).orElse(null) != null) return false;
        if (findByEmail(email) != null) return false;
=======
        if (username == null || username.isBlank()) {
            return false;
        }
        if (userRepository.findByUsername(username).orElse(null) != null) {
            return false;
        }
>>>>>>> 45d36148360d8c7163272930fb5570d1713c521f
        userRepository.save(new User(username, passwordEncoder.encode(password), email));
        return true;
    }

    public boolean resetPasswordByEmail(String email, String newPassword) {
        User u = findByEmail(email);
<<<<<<< HEAD
        if (u == null) return false;
        u.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(u);
=======
        if (u == null) {
            return false;
        }
        u.setPassword(newPassword);
>>>>>>> 45d36148360d8c7163272930fb5570d1713c521f
        return true;
    }

}
