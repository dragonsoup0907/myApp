package com.inzent.taskhistory.dto.request;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.TaskStatus;

// 업무 목록 검색 조건. 쿼리 스트링(?searchType=TITLE&keyword=...)이 이 객체로 들어온다
public record TaskSearchCondition(
        String searchType,   // TITLE, WRITER, ASSIGNEE (없으면 제목 검색)
        String keyword,
        TaskStatus status,
        Importance importance,
        Long epicId,
        Boolean mine         // true면 내 업무만
) {
}
