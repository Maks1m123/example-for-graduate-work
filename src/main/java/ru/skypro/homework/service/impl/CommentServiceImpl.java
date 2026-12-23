package ru.skypro.homework.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.dto.Comment;
import ru.skypro.homework.dto.Comments;
import ru.skypro.homework.dto.CreateOrUpdateComment;
import ru.skypro.homework.dto.Role;
import ru.skypro.homework.entity.AdEntity;
import ru.skypro.homework.entity.CommentEntity;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.AdRepository;
import ru.skypro.homework.repository.CommentRepository;
import ru.skypro.homework.service.CommentService;
import ru.skypro.homework.service.UserService;

import javax.persistence.EntityNotFoundException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final AdRepository adRepository;
    private final UserService userService;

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
    @Transactional(readOnly = true)
    public List<CommentEntity> findByAdId(Integer adId) {
        List<CommentEntity> comments = commentRepository.findAllByAdIdOrderByCreatedAtAsc(adId);
        return comments == null ? Collections.emptyList() : comments;
    }

    @Override
    @Transactional(readOnly = true)
    public long countByAdId(Integer adId) {
        return commentRepository.countByAdId(adId);
    }

    @Override
    @Transactional
    public void deleteByAdId(Integer adId) {
        commentRepository.deleteAllByAdId(adId);
    }

    @Override
    @Transactional(readOnly = true)
    public Comments getCommentsByAdId(Integer adId) {
        getAd(adId);
        return toCommentsDto(commentRepository.findAllByAdIdOrderByCreatedAtAsc(adId));
    }

    @Override
    @Transactional
    public Comment addComment(String email, Integer adId, CreateOrUpdateComment createOrUpdateComment) {
        if (createOrUpdateComment == null) {
            throw new IllegalArgumentException("Comment text is required");
        }
        AdEntity ad = getAd(adId);
        UserEntity author = userService.getEntityByEmail(email);
        CommentEntity comment = toEntity(createOrUpdateComment, ad, author);
        return toDto(commentRepository.save(comment));
    }

    @Override
    @Transactional
    public Comment updateComment(String email, Integer adId, Integer commentId,
                                 CreateOrUpdateComment createOrUpdateComment) {
        if (createOrUpdateComment == null) {
            throw new IllegalArgumentException("Comment text is required");
        }
        CommentEntity comment = getCommentForModification(email, adId, commentId);
        updateEntity(comment, createOrUpdateComment);
        return toDto(commentRepository.save(comment));
    }

    @Override
    @Transactional
    public void deleteComment(String email, Integer adId, Integer commentId) {
        CommentEntity comment = getCommentForModification(email, adId, commentId);
        commentRepository.delete(comment);
    }

    private AdEntity getAd(Integer adId) {
        return adRepository.findById(adId)
                .orElseThrow(() -> new EntityNotFoundException("Ad not found: " + adId));
    }

    private CommentEntity getCommentForModification(String email, Integer adId, Integer commentId) {
        AdEntity ad = getAd(adId);
        CommentEntity comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new EntityNotFoundException("Comment not found: " + commentId));
        if (comment.getAd() == null || !comment.getAd().getId().equals(ad.getId())) {
            throw new EntityNotFoundException("Comment " + commentId + " not found for ad " + adId);
        }
        UserEntity currentUser = userService.getEntityByEmail(email);
        boolean isOwner = comment.getAuthor() != null
                && comment.getAuthor().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Only the comment author or an administrator can modify this comment");
        }
        return comment;
    }
}
