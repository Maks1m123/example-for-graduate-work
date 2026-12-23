package ru.skypro.homework.service;

import org.springframework.web.multipart.MultipartFile;
import ru.skypro.homework.dto.Ad;
import ru.skypro.homework.dto.Ads;
import ru.skypro.homework.dto.CreateOrUpdateAd;
import ru.skypro.homework.dto.ExtendedAd;
import ru.skypro.homework.entity.AdEntity;

import java.util.List;
import java.util.Optional;

public interface AdService {

    Ad toAdDto(AdEntity ad);

    ExtendedAd toExtendedAdDto(AdEntity ad);

    Ads toAdsDto(List<AdEntity> ads);

    AdEntity toEntity(CreateOrUpdateAd createOrUpdateAd);

    void updateEntity(AdEntity ad, CreateOrUpdateAd createOrUpdateAd);

    AdEntity save(AdEntity ad);

    Optional<AdEntity> findById(Integer id);

    List<AdEntity> findByAuthorId(Integer authorId);

    Ads getAllAds();

    Ads getAdsByAuthor(String email);

    ExtendedAd getAdById(Integer id);

    Ad addAd(String email, CreateOrUpdateAd createOrUpdateAd, MultipartFile image);

    Ad updateAd(String email, Integer id, CreateOrUpdateAd createOrUpdateAd);

    void removeAd(String email, Integer id);

    byte[] updateAdImage(String email, Integer id, MultipartFile image);
}
