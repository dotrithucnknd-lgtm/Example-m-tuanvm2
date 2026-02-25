package com.cereal_management.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.cereal_management.model.User;
import com.cereal_management.model.UserRole;
import com.cereal_management.model.Role;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.UserRoleRepository;
import com.cereal_management.repository.RoleRepository;

import java.util.ArrayList;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        String email = username == null ? "" : username.trim().toLowerCase();
        if (!email.endsWith("@gmail.com")) {
            throw new UsernameNotFoundException("Only Gmail accounts are allowed");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        List<UserRole> userRoles = userRoleRepository.findByUserId(user.getUserId());
        List<GrantedAuthority> authorities = new ArrayList<>();

        for (UserRole ur : userRoles) {
            Role role = roleRepository.findByRoleId(ur.getRoleId())
                .orElseThrow(() -> new RuntimeException("Role not found"));

            String roleCode = role.getRoleCode();
            if (roleCode != null && !roleCode.startsWith("ROLE_")) {
                roleCode = "ROLE_" + roleCode;
            }
            authorities.add(new SimpleGrantedAuthority(roleCode));
        }

        if (authorities.isEmpty()) {
            // Fallback for local data that has not mapped USER_ROLE yet.
            authorities.add(new SimpleGrantedAuthority("ROLE_WAREHOUSE_STAFF"));
        }

        return new org.springframework.security.core.userdetails.User(
            user.getUsername(),
            user.getPassword(),
            authorities
        );
    }
}
