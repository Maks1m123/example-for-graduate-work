package ru.skypro.homework.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skypro.homework.entity.CommentEntity;

import java.util.List;

public interface CommentRepository extends JpaRepository<CommentEntity, Integer> {

    List<CommentEntity> findAllByAdIdOrderByCreatedAtAsc(Integer adId);

    long countByAdId(Integer adId);

    void deleteAllByAdId(Integer adId);
}
