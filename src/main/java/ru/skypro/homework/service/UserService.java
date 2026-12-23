package ru.skypro.homework.service;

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
}
