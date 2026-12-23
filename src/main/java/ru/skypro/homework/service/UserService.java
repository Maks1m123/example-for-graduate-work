package ru.skypro.homework.service;

import org.springframework.web.multipart.MultipartFile;
import ru.skypro.homework.dto.NewPassword;
import ru.skypro.homework.dto.Register;
import ru.skypro.homework.dto.UpdateUser;
import ru.skypro.homework.dto.User;
import ru.skypro.homework.entity.UserEntity;

import java.util.Optional;

public interface UserService {

    User toDto(UserEntity user);

    UserEntity toEntity(Register register);

    void updateEntity(UserEntity user, UpdateUser updateUser);

    UserEntity save(UserEntity user);

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    UserEntity getEntityByEmail(String email);

    User getCurrentUser(String email);

    UpdateUser updateCurrentUser(String email, UpdateUser updateUser);

    void updateCurrentUserImage(String email, MultipartFile image);

    void changePassword(String email, NewPassword newPassword);
}
