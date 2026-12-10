package com.moodtoon.admin;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class AdminModels {
    private AdminModels() {
    }

    public record WebtoonInput(
        String title,
        String pictureWriter,
        String storyWriter,
        String description,
        String thumbnailUrl,
        String genreId,
        String ageRating,
        List<String> platformIds
    ) {
    }

    public record WebtoonEntry(
        String id,
        String title,
        String pictureWriter,
        String storyWriter,
        String description,
        String thumbnailUrl,
        String genreId,
        String ageRating,
        List<String> platformIds
    ) {
    }

    public record Member(UUID id, String username, String role, boolean blocked, OffsetDateTime blockedUntil) {
    }

    public record BlockInput(Boolean blocked, Integer hours) {
    }

    public record Banner(String imageUrl, String altText, String linkUrl) {
    }
}
