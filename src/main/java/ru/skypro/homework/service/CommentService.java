package ru.skypro.homework.service;

import ru.skypro.homework.dto.Comment;
import ru.skypro.homework.dto.Comments;
import ru.skypro.homework.dto.CreateOrUpdateComment;
import ru.skypro.homework.entity.AdEntity;
import ru.skypro.homework.entity.CommentEntity;
import ru.skypro.homework.entity.UserEntity;

import java.util.List;

public interface CommentService {

    Comment toDto(CommentEntity comment);

    Comments toCommentsDto(List<CommentEntity> comments);

    CommentEntity toEntity(CreateOrUpdateComment createOrUpdateComment,
                           AdEntity ad,
                           UserEntity author);

    void updateEntity(CommentEntity comment, CreateOrUpdateComment createOrUpdateComment);

    CommentEntity save(CommentEntity comment);

    List<CommentEntity> findByAdId(Integer adId);

    long countByAdId(Integer adId);

    void deleteByAdId(Integer adId);

    Comments getCommentsByAdId(Integer adId);

    Comment addComment(String email, Integer adId, CreateOrUpdateComment createOrUpdateComment);

    Comment updateComment(String email, Integer adId, Integer commentId,
                          CreateOrUpdateComment createOrUpdateComment);

    void deleteComment(String email, Integer adId, Integer commentId);
}
