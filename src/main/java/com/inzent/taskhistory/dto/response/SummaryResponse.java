package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDate;
import java.util.List;

// 요약 화면 한 번에 그릴 데이터 (화면의 카드 순서대로)
public record SummaryResponse(
        Recent recent,
        List<StatusItem> statusCounts,
        List<ActivityResponse> activities,
        List<WorkloadItem> workload,
        Weekly weekly,
        NextWeek nextWeek
) {

    // 맨 위 카드 4개
    public record Recent(long created, long updated, long completed, long dueSoon) {
    }

    public record StatusItem(TaskStatus status, long count) {
    }

    // 담당자별 미완료 업무
    public record WorkloadItem(String name, boolean left, long count, int percent) {
    }

    // 주간보고 카드 (이번 주, 내 업무)
    public record Weekly(LocalDate weekStart, LocalDate weekEnd, List<String> myDoneTitles) {
    }

    // 차주 계획 카드 (다음 주, 내 업무)
    public record NextWeek(LocalDate weekStart, LocalDate weekEnd, List<String> myPlanTitles) {
    }
}
