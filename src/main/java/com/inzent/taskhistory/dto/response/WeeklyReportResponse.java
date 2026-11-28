package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// 주간보고 데이터. 글자는 화면(JS)에서 만든다
public record WeeklyReportResponse(
        String spaceName, LocalDate weekStart, LocalDate weekEnd,
        String scope, String memberName,
        List<Item> tasks
) {

    // mine이 false면 남의 업무 안에서 내가 완료한 하위 작업. 이때 doneSubtasks는 내 것만
    // reporter는 이 줄이 누구의 보고 내용인지 (스페이스 전체 범위에서 사람별로 묶을 때 쓴다)
    public record Item(
            Long id, String title,
            @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime completedAt,
            PersonResponse assignee, PersonResponse reporter, boolean mine,
            List<String> doneSubtasks
    ) {
    }
}
