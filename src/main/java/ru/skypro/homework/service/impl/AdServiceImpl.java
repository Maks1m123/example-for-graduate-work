package ru.skypro.homework.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.dto.Ad;
import ru.skypro.homework.dto.Ads;
import ru.skypro.homework.dto.CreateOrUpdateAd;
import ru.skypro.homework.dto.ExtendedAd;
import ru.skypro.homework.entity.AdEntity;
import ru.skypro.homework.entity.UserEntity;
import ru.skypro.homework.repository.AdRepository;
import ru.skypro.homework.service.AdService;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdServiceImpl implements AdService {

    private final AdRepository adRepository;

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
    public Optional<AdEntity> findById(Integer id) {
        return adRepository.findById(id);
    }

    @Override
    public List<AdEntity> findByAuthorId(Integer authorId) {
        List<AdEntity> ads = adRepository.findAllByAuthorId(authorId);
        return ads == null ? Collections.emptyList() : ads;
    }
}
