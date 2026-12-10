package com.moodtoon.webtoon;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class PopularGenreGroups {
    // Match case-insensitively after removing whitespace from the stored genre name.
    private static final Map<String, List<String>> NAMES = Map.ofEntries(
        Map.entry("fantasy", List.of("판타지", "정통판타지", "현대판타지", "퓨전판타지", "다크판타지")),
        Map.entry("romance", List.of("로맨스", "순정", "로맨스/순정", "로맨스(이성애)", "현대로맨스", "멜로", "로맨틱코미디", "로코")),
        Map.entry("action", List.of("액션", "액션/무협", "격투", "배틀")),
        Map.entry("drama", List.of("드라마", "휴먼드라마")),
        Map.entry("daily", List.of("일상", "생활", "일상/생활", "일상(학원)", "학원", "학원물", "학원/일상")),
        Map.entry("thriller", List.of("스릴러", "공포", "스릴러/공포", "공포/스릴러", "호러", "미스터리", "추리", "범죄", "서스펜스")),
        Map.entry("sports", List.of("스포츠", "운동")),
        Map.entry("romance-fantasy", List.of("로판", "로맨스판타지", "판타지로맨스", "로맨스/판타지", "판타지/로맨스")),
        Map.entry("martial-arts", List.of("무협", "무협/액션", "정통무협", "무협판타지")),
        Map.entry("comedy", List.of("개그", "코미디", "개그/코미디", "유머")),
        Map.entry("cooking", List.of("요리", "음식", "미식", "먹방", "요리/음식")),
        Map.entry("sf", List.of("sf", "sci-fi", "공상과학", "과학소설", "사이언스픽션")),
        Map.entry("history", List.of("역사", "사극", "시대극", "역사/시대", "역사/사극"))
    );

    private PopularGenreGroups() {
    }

    static List<String> namesFor(String group) {
        if (group.equals("other")) {
            return NAMES.values().stream().flatMap(List::stream).toList();
        }
        var names = NAMES.get(group);
        if (names == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지원하지 않는 인기 웹툰 장르입니다.");
        }
        return names;
    }
}
