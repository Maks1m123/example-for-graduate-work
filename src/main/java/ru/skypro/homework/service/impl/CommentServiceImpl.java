package ru.skypro.homework.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.dto.Comment;
import ru.skypro.homework.dto.Comments;
import ru.skypro.homework.dto.CreateOrUpdateComment;
import ru.skypro.homework.entity.AdEntity;
import ru.skypro.homework.entity.CommentEntity;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.CommentRepository;
import ru.skypro.homework.service.CommentService;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;

    @Override
    public Comment toDto(CommentEntity comment) {
        if (comment == null) {
            return null;
        }
        Comment dto = new Comment();
        dto.setPk(comment.getId());
        dto.setText(comment.getText());
        dto.setCreatedAt(comment.getCreatedAt());

        UserEntity author = comment.getAuthor();
        if (author != null) {
            dto.setAuthor(author.getId());
            dto.setAuthorImage(author.getImage());
            dto.setAuthorFirstName(author.getFirstName());
        }
        return dto;
    }

    @Override
    public Comments toCommentsDto(List<CommentEntity> comments) {
        if (comments == null) {
            return null;
        }
        List<Comment> results = comments.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        Comments dto = new Comments();
        dto.setCount(results.size());
        dto.setResults(results);
        return dto;
    }

    @Override
    public CommentEntity toEntity(CreateOrUpdateComment createOrUpdateComment,
                                  AdEntity ad,
                                  UserEntity author) {
        if (createOrUpdateComment == null) {
            return null;
        }
        CommentEntity comment = new CommentEntity();
        comment.setText(createOrUpdateComment.getText());
        comment.setAd(ad);
        comment.setAuthor(author);
        comment.setCreatedAt(System.currentTimeMillis());
        return comment;
    }

    @Override
    public void updateEntity(CommentEntity comment, CreateOrUpdateComment createOrUpdateComment) {
        if (comment == null || createOrUpdateComment == null) {
            return;
        }
        if (createOrUpdateComment.getText() != null) {
            comment.setText(createOrUpdateComment.getText());
        }
    }

    @Override
    @Transactional
    public CommentEntity save(CommentEntity comment) {
        return commentRepository.save(comment);
    }

    @Override
    public List<CommentEntity> findByAdId(Integer adId) {
        List<CommentEntity> comments = commentRepository.findAllByAdIdOrderByCreatedAtAsc(adId);
        return comments == null ? Collections.emptyList() : comments;
    }

    @Override
    public long countByAdId(Integer adId) {
        return commentRepository.countByAdId(adId);
    }

    @Override
    @Transactional
    public void deleteByAdId(Integer adId) {
        commentRepository.deleteAllByAdId(adId);
    }
}
