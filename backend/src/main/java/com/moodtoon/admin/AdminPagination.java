package com.moodtoon.admin;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class AdminPagination {
    private static final int PAGE_SIZE = 30;
    static final int QUERY_LIMIT = PAGE_SIZE + 1;

    private AdminPagination() {
    }

    static long offset(int page) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호를 확인해 주세요.");
        }
        return (long) PAGE_SIZE * page;
    }
}
