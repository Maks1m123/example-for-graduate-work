package ru.skypro.homework.service;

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
}
