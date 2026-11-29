package com.inzent.taskhistory.dto.response;

import java.time.LocalDate;
import java.util.List;

// 내 차주 계획 데이터. 글자는 화면(JS)에서 만든다. tasks는 내 업무 먼저, 그다음 남의 업무 (각각 마감일 빠른 순)
public record NextWeekPlanResponse(LocalDate weekStart, LocalDate weekEnd, List<Item> tasks) {

    // 업무 제목과 그 아래에 쓸 미완료 하위 작업 제목들
    public record Item(String title, List<String> openSubtasks) {
    }
}
