package ru.skypro.homework.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.dto.Register;
import ru.skypro.homework.service.AuthService;
import ru.skypro.homework.service.UserService;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;

    @Override
    public boolean login(String userName, String password) {
        if (userName == null || password == null) {
            return false;
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(userName, password));
            return true;
        } catch (AuthenticationException exception) {
            return false;
        }
    }

    @Override
    @Transactional
    public boolean register(Register register) {
        if (register == null || register.getUsername() == null
                || register.getPassword() == null) {
            return false;
        }
        if (userService.existsByEmail(register.getUsername())) {
            return false;
        }
        userService.save(userService.toEntity(register));
        return true;
    }
}
