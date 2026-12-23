package ru.skypro.homework.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.skypro.homework.dto.NewPassword;
import ru.skypro.homework.dto.Register;
import ru.skypro.homework.dto.Role;
import ru.skypro.homework.dto.UpdateUser;
import ru.skypro.homework.dto.User;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.UserRepository;
import ru.skypro.homework.service.ImageStorageService;
import ru.skypro.homework.service.UserService;

import javax.persistence.EntityNotFoundException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ImageStorageService imageStorageService;

    @Override
    public User toDto(UserEntity user) {
        if (user == null) {
            return null;
        }
        User dto = new User();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole());
        dto.setImage(user.getImage());
        return dto;
    }

    @Override
    public UserEntity toEntity(Register register) {
        if (register == null) {
            return null;
        }
        UserEntity user = new UserEntity();
        user.setEmail(register.getUsername());
        user.setPassword(register.getPassword() == null
                ? null
                : passwordEncoder.encode(register.getPassword()));
        user.setFirstName(register.getFirstName());
        user.setLastName(register.getLastName());
        user.setPhone(register.getPhone());
        user.setRole(register.getRole() == null ? Role.USER : register.getRole());
        return user;
    }

    @Override
    public void updateEntity(UserEntity user, UpdateUser updateUser) {
        if (user == null || updateUser == null) {
            return;
        }
        if (updateUser.getFirstName() != null) {
            user.setFirstName(updateUser.getFirstName());
        }
        if (updateUser.getLastName() != null) {
            user.setLastName(updateUser.getLastName());
        }
        if (updateUser.getPhone() != null) {
            user.setPhone(updateUser.getPhone());
        }
    }

    @Override
    @Transactional
    public UserEntity save(UserEntity user) {
        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserEntity> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    @Transactional(readOnly = true)
    public UserEntity getEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + email));
    }

    @Override
    @Transactional(readOnly = true)
    public User getCurrentUser(String email) {
        return toDto(getEntityByEmail(email));
    }

    @Override
    @Transactional
    public UpdateUser updateCurrentUser(String email, UpdateUser updateUser) {
        if (updateUser == null) {
            throw new IllegalArgumentException("Update data is required");
        }
        UserEntity user = getEntityByEmail(email);
        updateEntity(user, updateUser);
        userRepository.save(user);

        UpdateUser result = new UpdateUser();
        result.setFirstName(user.getFirstName());
        result.setLastName(user.getLastName());
        result.setPhone(user.getPhone());
        return result;
    }

    @Override
    @Transactional
    public void updateCurrentUserImage(String email, MultipartFile image) {
        UserEntity user = getEntityByEmail(email);
        String oldImage = user.getImage();
        String newImage = imageStorageService.save(image);
        user.setImage(newImage);
        userRepository.save(user);
        imageStorageService.delete(oldImage);
    }

    @Override
    @Transactional
    public void changePassword(String email, NewPassword newPassword) {
        if (newPassword == null || newPassword.getCurrentPassword() == null
                || newPassword.getNewPassword() == null) {
            throw new IllegalArgumentException("Passwords are required");
        }
        UserEntity user = getEntityByEmail(email);
        if (!passwordEncoder.matches(newPassword.getCurrentPassword(), user.getPassword())) {
            throw new AccessDeniedException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(newPassword.getNewPassword()));
        userRepository.save(user);
    }
}
