package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.response.ActivityResponse;
import com.inzent.taskhistory.dto.response.NextWeekPlanResponse;
import com.inzent.taskhistory.dto.response.SummaryResponse;
import com.inzent.taskhistory.dto.response.WeeklyReportResponse;
import com.inzent.taskhistory.service.SummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/spaces/{spaceId}")
@RequiredArgsConstructor
public class SummaryApiController {

    private final SummaryService summaryService;

    // 요약 (멤버)
    @GetMapping("/summary") // 200 OK
    public SummaryResponse summary(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                   @PathVariable Long spaceId) {
        return summaryService.summary(spaceId, loginMember);
    }

    // 최근 활동 더 불러오기 (멤버): 마지막으로 받은 히스토리(beforeId)보다 오래된 20건
    @GetMapping("/summary/activities") // 200 OK
    public List<ActivityResponse> activities(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @PathVariable Long spaceId,
                                             @RequestParam Long beforeId) {
        return summaryService.moreActivities(spaceId, loginMember, beforeId);
    }

    // 내 주간보고 데이터 (멤버). weekStart는 월요일 날짜, 없으면 이번 주
    @GetMapping("/weekly-report") // 200 OK
    public WeeklyReportResponse weeklyReport(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @PathVariable Long spaceId,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return summaryService.report(spaceId, loginMember, weekStart);
    }

    // 내 차주 계획 데이터 (멤버). 다음 주가 마감인 미완료 업무
    @GetMapping("/next-week-plan") // 200 OK
    public NextWeekPlanResponse nextWeekPlan(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                             @PathVariable Long spaceId) {
        return summaryService.nextWeekPlan(spaceId, loginMember);
    }
}
