package ru.skypro.homework.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.skypro.homework.dto.Ad;
import ru.skypro.homework.dto.Ads;
import ru.skypro.homework.dto.CreateOrUpdateAd;
import ru.skypro.homework.dto.ExtendedAd;
import ru.skypro.homework.dto.Role;
import ru.skypro.homework.entity.AdEntity;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.AdRepository;
import ru.skypro.homework.service.AdService;
import ru.skypro.homework.service.CommentService;
import ru.skypro.homework.service.ImageStorageService;
import ru.skypro.homework.service.UserService;

import javax.persistence.EntityNotFoundException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdServiceImpl implements AdService {

    private final AdRepository adRepository;
    private final UserService userService;
    private final CommentService commentService;
    private final ImageStorageService imageStorageService;

    @Override
    public Ad toAdDto(AdEntity ad) {
        if (ad == null) {
            return null;
        }
        Ad dto = new Ad();
        dto.setPk(ad.getId());
        dto.setAuthor(ad.getAuthor() == null ? null : ad.getAuthor().getId());
        dto.setImage(ad.getImage());
        dto.setPrice(ad.getPrice());
        dto.setTitle(ad.getTitle());
        return dto;
    }

    @Override
    public ExtendedAd toExtendedAdDto(AdEntity ad) {
        if (ad == null) {
            return null;
        }
        ExtendedAd dto = new ExtendedAd();
        dto.setPk(ad.getId());
        dto.setDescription(ad.getDescription());
        dto.setImage(ad.getImage());
        dto.setPrice(ad.getPrice());
        dto.setTitle(ad.getTitle());

        UserEntity author = ad.getAuthor();
        if (author != null) {
            dto.setAuthorFirstName(author.getFirstName());
            dto.setAuthorLastName(author.getLastName());
            dto.setEmail(author.getEmail());
            dto.setPhone(author.getPhone());
        }
        return dto;
    }

    @Override
    public Ads toAdsDto(List<AdEntity> ads) {
        if (ads == null) {
            return null;
        }
        List<Ad> results = ads.stream()
                .map(this::toAdDto)
                .collect(Collectors.toList());
        Ads dto = new Ads();
        dto.setCount(results.size());
        dto.setResults(results);
        return dto;
    }

    @Override
    public AdEntity toEntity(CreateOrUpdateAd createOrUpdateAd) {
        if (createOrUpdateAd == null) {
            return null;
        }
        AdEntity ad = new AdEntity();
        ad.setTitle(createOrUpdateAd.getTitle());
        ad.setPrice(createOrUpdateAd.getPrice());
        ad.setDescription(createOrUpdateAd.getDescription());
        return ad;
    }

    @Override
    public void updateEntity(AdEntity ad, CreateOrUpdateAd createOrUpdateAd) {
        if (ad == null || createOrUpdateAd == null) {
            return;
        }
        if (createOrUpdateAd.getTitle() != null) {
            ad.setTitle(createOrUpdateAd.getTitle());
        }
        if (createOrUpdateAd.getPrice() != null) {
            ad.setPrice(createOrUpdateAd.getPrice());
        }
        if (createOrUpdateAd.getDescription() != null) {
            ad.setDescription(createOrUpdateAd.getDescription());
        }
    }

    @Override
    @Transactional
    public AdEntity save(AdEntity ad) {
        return adRepository.save(ad);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AdEntity> findById(Integer id) {
        return adRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdEntity> findByAuthorId(Integer authorId) {
        List<AdEntity> ads = adRepository.findAllByAuthorId(authorId);
        return ads == null ? Collections.emptyList() : ads;
    }

    @Override
    @Transactional(readOnly = true)
    public Ads getAllAds() {
        return toAdsDto(adRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public Ads getAdsByAuthor(String email) {
        UserEntity user = userService.getEntityByEmail(email);
        return toAdsDto(adRepository.findAllByAuthorId(user.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public ExtendedAd getAdById(Integer id) {
        AdEntity ad = adRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Ad not found: " + id));
        return toExtendedAdDto(ad);
    }

    @Override
    @Transactional
    public Ad addAd(String email, CreateOrUpdateAd createOrUpdateAd, MultipartFile image) {
        if (createOrUpdateAd == null) {
            throw new IllegalArgumentException("Ad properties are required");
        }
        UserEntity author = userService.getEntityByEmail(email);
        String imagePath = imageStorageService.save(image);

        AdEntity ad = toEntity(createOrUpdateAd);
        ad.setAuthor(author);
        ad.setImage(imagePath);
        return toAdDto(adRepository.save(ad));
    }

    @Override
    @Transactional
    public Ad updateAd(String email, Integer id, CreateOrUpdateAd createOrUpdateAd) {
        if (createOrUpdateAd == null) {
            throw new IllegalArgumentException("Ad properties are required");
        }
        AdEntity ad = getAdForModification(email, id);
        updateEntity(ad, createOrUpdateAd);
        return toAdDto(adRepository.save(ad));
    }

    @Override
    @Transactional
    public void removeAd(String email, Integer id) {
        AdEntity ad = getAdForModification(email, id);
        String image = ad.getImage();
        commentService.deleteByAdId(id);
        adRepository.delete(ad);
        imageStorageService.delete(image);
    }

    @Override
    @Transactional
    public byte[] updateAdImage(String email, Integer id, MultipartFile image) {
        AdEntity ad = getAdForModification(email, id);
        String oldImage = ad.getImage();
        String newImage = imageStorageService.save(image);
        ad.setImage(newImage);
        adRepository.save(ad);
        imageStorageService.delete(oldImage);
        try {
            return image.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read uploaded image", e);
        }
    }

    private AdEntity getAdForModification(String email, Integer id) {
        AdEntity ad = adRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Ad not found: " + id));
        UserEntity currentUser = userService.getEntityByEmail(email);
        boolean isOwner = ad.getAuthor() != null
                && ad.getAuthor().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Only the ad author or an administrator can modify this ad");
        }
        return ad;
    }
}
