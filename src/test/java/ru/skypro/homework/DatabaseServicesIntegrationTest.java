package ru.skypro.homework;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.dto.Ad;
import ru.skypro.homework.dto.Ads;
import ru.skypro.homework.dto.Comment;
import ru.skypro.homework.dto.Comments;
import ru.skypro.homework.dto.CreateOrUpdateAd;
import ru.skypro.homework.dto.CreateOrUpdateComment;
import ru.skypro.homework.dto.ExtendedAd;
import ru.skypro.homework.dto.Register;
import ru.skypro.homework.dto.Role;
import ru.skypro.homework.dto.UpdateUser;
import ru.skypro.homework.dto.User;
import ru.skypro.homework.entity.AdEntity;
import ru.skypro.homework.entity.CommentEntity;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.AdRepository;
import ru.skypro.homework.repository.CommentRepository;
import ru.skypro.homework.repository.UserRepository;
import ru.skypro.homework.service.AdService;
import ru.skypro.homework.service.CommentService;
import ru.skypro.homework.service.UserService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class DatabaseServicesIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private AdService adService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdRepository adRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldPersistEntitiesAndMapThemToDtoAndBack() {
        Register register = new Register();
        register.setUsername("max@example.com");
        register.setPassword("password123");
        register.setFirstName("Max");
        register.setLastName("Ivanov");
        register.setPhone("+79990001122");
        register.setRole(Role.USER);

        UserEntity user = userService.toEntity(register);
        user.setImage("/images/avatars/max.png");
        user = userRepository.saveAndFlush(user);

        assertNotNull(user.getId());
        assertTrue(passwordEncoder.matches("password123", user.getPassword()));
        assertTrue(userService.existsByEmail("max@example.com"));
        assertEquals(user.getId(), userService.findByEmail("max@example.com").orElseThrow().getId());

        User userDto = userService.toDto(user);
        assertEquals(user.getId(), userDto.getId());
        assertEquals("max@example.com", userDto.getEmail());
        assertEquals("Max", userDto.getFirstName());
        assertEquals("Ivanov", userDto.getLastName());
        assertEquals("+79990001122", userDto.getPhone());
        assertEquals(Role.USER, userDto.getRole());
        assertEquals("/images/avatars/max.png", userDto.getImage());

        CreateOrUpdateAd createAd = new CreateOrUpdateAd();
        createAd.setTitle("Selling a laptop");
        createAd.setPrice(50000);
        createAd.setDescription("Good condition, pickup in Moscow");

        AdEntity ad = adService.toEntity(createAd);
        ad.setAuthor(user);
        ad.setImage("/images/ads/laptop.png");
        ad = adRepository.saveAndFlush(ad);

        assertNotNull(ad.getId());
        assertEquals(1, adService.findByAuthorId(user.getId()).size());

        Ad adDto = adService.toAdDto(ad);
        assertEquals(ad.getId(), adDto.getPk());
        assertEquals(user.getId(), adDto.getAuthor());
        assertEquals("Selling a laptop", adDto.getTitle());
        assertEquals(50000, adDto.getPrice());
        assertEquals("/images/ads/laptop.png", adDto.getImage());

        ExtendedAd extendedAd = adService.toExtendedAdDto(ad);
        assertEquals(ad.getId(), extendedAd.getPk());
        assertEquals("Max", extendedAd.getAuthorFirstName());
        assertEquals("Ivanov", extendedAd.getAuthorLastName());
        assertEquals("max@example.com", extendedAd.getEmail());
        assertEquals("+79990001122", extendedAd.getPhone());
        assertEquals("Good condition, pickup in Moscow", extendedAd.getDescription());

        Ads adsDto = adService.toAdsDto(List.of(ad));
        assertEquals(1, adsDto.getCount());
        assertEquals(1, adsDto.getResults().size());
        assertEquals(ad.getId(), adsDto.getResults().get(0).getPk());

        CreateOrUpdateComment createComment = new CreateOrUpdateComment();
        createComment.setText("Is the price negotiable?");

        CommentEntity comment = commentService.toEntity(createComment, ad, user);
        comment = commentRepository.saveAndFlush(comment);

        assertNotNull(comment.getId());
        assertNotNull(comment.getCreatedAt());
        assertEquals(1, commentService.countByAdId(ad.getId()));

        Comment commentDto = commentService.toDto(comment);
        assertEquals(comment.getId(), commentDto.getPk());
        assertEquals(user.getId(), commentDto.getAuthor());
        assertEquals("/images/avatars/max.png", commentDto.getAuthorImage());
        assertEquals("Max", commentDto.getAuthorFirstName());
        assertEquals(comment.getCreatedAt(), commentDto.getCreatedAt());
        assertEquals("Is the price negotiable?", commentDto.getText());

        Comments commentsDto = commentService.toCommentsDto(commentService.findByAdId(ad.getId()));
        assertEquals(1, commentsDto.getCount());
        assertEquals(1, commentsDto.getResults().size());
        assertEquals(comment.getId(), commentsDto.getResults().get(0).getPk());

        UpdateUser updateUser = new UpdateUser();
        updateUser.setFirstName("Maksim");
        updateUser.setPhone("+79990003344");
        userService.updateEntity(user, updateUser);
        assertEquals("Maksim", user.getFirstName());
        assertEquals("Ivanov", user.getLastName());
        assertEquals("+79990003344", user.getPhone());

        CreateOrUpdateAd updateAd = new CreateOrUpdateAd();
        updateAd.setPrice(45000);
        adService.updateEntity(ad, updateAd);
        assertEquals("Selling a laptop", ad.getTitle());
        assertEquals(45000, ad.getPrice());

        CreateOrUpdateComment updateComment = new CreateOrUpdateComment();
        updateComment.setText("Price reduced to 45000");
        commentService.updateEntity(comment, updateComment);
        assertEquals("Price reduced to 45000", comment.getText());
        assertEquals(comment.getCreatedAt(), commentService.toDto(comment).getCreatedAt());
    }
}
