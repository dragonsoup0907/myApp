package com.inzent.taskhistory.dto.response;

import java.time.LocalDate;
import java.util.List;

// 내 주간보고 데이터. 글자는 화면(JS)에서 만든다. tasks는 완료 시각 오래된 순
public record WeeklyReportResponse(LocalDate weekStart, LocalDate weekEnd, List<Item> tasks) {

    // 업무 제목과 그 아래에 쓸 완료한 하위 작업 제목들
    public record Item(String title, List<String> doneSubtasks) {
    }
}
