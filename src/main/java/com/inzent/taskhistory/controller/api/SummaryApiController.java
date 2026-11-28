package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.response.ActivityResponse;
import com.inzent.taskhistory.dto.response.SummaryResponse;
import com.inzent.taskhistory.dto.response.WeeklyReportResponse;
import com.inzent.taskhistory.service.SummaryService;
import com.inzent.taskhistory.service.WeeklyReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/spaces/{spaceId}")
@RequiredArgsConstructor
public class SummaryApiController {

    private final SummaryService summaryService;
    private final WeeklyReportService weeklyReportService;

    // 요약 (멤버)
    @GetMapping("/summary")
    public SummaryResponse summary(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                   @PathVariable Long spaceId) {
        return summaryService.summary(spaceId, loginMember);
    }

    // 최근 활동 더 불러오기 (멤버): 마지막으로 받은 항목(시각, 종류, id)보다 오래된 20건
    @GetMapping("/summary/activities")
    public List<ActivityResponse> activities(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @PathVariable Long spaceId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime before,
                                             @RequestParam String beforeType,
                                             @RequestParam Long beforeId) {
        return summaryService.moreActivities(spaceId, loginMember, before, beforeType, beforeId);
    }

    // 주간보고 데이터 (멤버). weekStart는 월요일 날짜, 없으면 이번 주
    @GetMapping("/weekly-report")
    public WeeklyReportResponse weeklyReport(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @PathVariable Long spaceId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
                                             @RequestParam(defaultValue = "MINE") String scope) {
        return weeklyReportService.report(spaceId, loginMember, weekStart, scope);
    }
}
