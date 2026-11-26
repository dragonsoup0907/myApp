package com.inzent.taskhistory.common;

import org.springframework.data.domain.Page;

import java.util.List;

// 페이지 응답. Spring Data의 page(0부터)를 화면용(1부터)으로 바꿔서 내려준다
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    // 변환
    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber() + 1, page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}