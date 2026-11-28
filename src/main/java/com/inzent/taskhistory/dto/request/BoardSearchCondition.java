package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.domain.Importance;

// 보드 필터. 쿼리 스트링이 이 객체로 들어온다
public record BoardSearchCondition(
        Long epicId,
        Importance importance,
        String keyword,      // 제목 검색
        Boolean mine,        // true면 내 업무만
        String due           // SOON(D-3 이내) 또는 DELAY(지연)
) {
}
