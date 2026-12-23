package ru.skypro.homework.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.dto.Role;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.UserRepository;

import java.util.Collection;

@Service
public class CustomUserDetailsManager implements UserDetailsManager {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomUserDetailsManager(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity user = userRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .build();
    }

    @Override
    @Transactional
    public void createUser(UserDetails user) {
        if (userRepository.existsByEmail(user.getUsername())) {
            throw new IllegalArgumentException("User already exists: " + user.getUsername());
        }
        UserEntity entity = UserEntity.builder()
                .email(user.getUsername())
                .password(user.getPassword())
                .role(resolveRole(user.getAuthorities()))
                .build();
        userRepository.save(entity);
    }

    @Override
    @Transactional
    public void updateUser(UserDetails user) {
        UserEntity entity = userRepository.findByEmail(user.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + user.getUsername()));
        entity.setPassword(user.getPassword());
        entity.setRole(resolveRole(user.getAuthorities()));
        userRepository.save(entity);
    }

    @Override
    @Transactional
    public void deleteUser(String username) {
        UserEntity entity = userRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        userRepository.delete(entity);
    }

    @Override
    @Transactional
    public void changePassword(String oldPassword, String newPassword) {
        org.springframework.security.core.Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }
        UserEntity entity = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + authentication.getName()));
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, entity.getPassword())) {
            throw new BadCredentialsException("Current password is invalid");
        }
        entity.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean userExists(String username) {
        return userRepository.existsByEmail(username);
    }

    private Role resolveRole(Collection<? extends GrantedAuthority> authorities) {
        if (authorities != null && authorities.stream()
                .anyMatch(authority -> ROLE_ADMIN.equals(authority.getAuthority()))) {
            return Role.ADMIN;
        }
        return Role.USER;
    }
}
