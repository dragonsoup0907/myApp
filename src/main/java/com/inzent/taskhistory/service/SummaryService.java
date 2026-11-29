package com.inzent.taskhistory.service;

import com.inzent.taskhistory.domain.DeletionLog;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.TaskHistory;
import com.inzent.taskhistory.domain.TaskStatus;
import com.inzent.taskhistory.dto.response.ActivityResponse;
import com.inzent.taskhistory.dto.response.SummaryResponse;
import com.inzent.taskhistory.dto.response.WeeklyReportResponse;
import com.inzent.taskhistory.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SummaryService {

    // 맨 위 카드의 기간 (지난 7일, 다음 7일)
    private static final int DAYS = 7;
    // 최근 활동 한 번에 보여 줄 개수
    private static final int ACTIVITY_SIZE = 20;
    // 같은 시각에 여러 건이 있어도 빠지지 않게 넉넉히 읽은 뒤 자른다
    private static final int ACTIVITY_FETCH = ACTIVITY_SIZE * 2;

    private final SpaceAccess spaceAccess;
    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final DeletionLogRepository deletionLogRepository;
    private final MemberRepository memberRepository;
    private final WeeklyReportService weeklyReportService;

    // 요약 화면 데이터 한 번에
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public SummaryResponse summary(Long spaceId, Member loginMember) {
        spaceAccess.requireMember(spaceId, loginMember);
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDateTime since = now.minusDays(DAYS);

        // 1. 맨 위 카드 4개
        SummaryResponse.Recent recent = new SummaryResponse.Recent(
                taskRepository.countBySpaceIdAndCreatedAtGreaterThanEqual(spaceId, since),
                taskRepository.countBySpaceIdAndUpdatedAtGreaterThanEqual(spaceId, since),
                taskHistoryRepository.countCompletedSince(spaceId, since),
                taskRepository.countDueBetween(spaceId, today, today.plusDays(DAYS)));

        // 2. 상태 개요: 0건인 상태도 넣는다
        Map<TaskStatus, Long> statusMap = new EnumMap<>(TaskStatus.class);
        for (StatusCount row : taskRepository.countByStatus(spaceId)) {
            statusMap.put(row.status(), row.count());
        }
        List<SummaryResponse.StatusItem> statusCounts = new ArrayList<>();
        for (TaskStatus status : TaskStatus.values()) {
            statusCounts.add(new SummaryResponse.StatusItem(status, statusMap.getOrDefault(status, 0L)));
        }

        // 3. 팀 업무량, 4. 최근 활동, 5. 주간보고 카드
        WeeklyReportResponse weekly = weeklyReportService.report(spaceId, loginMember, null);
        List<String> titles = new ArrayList<>();
        for (WeeklyReportResponse.Item item : weekly.tasks()) {
            titles.add(item.title());
        }
        return new SummaryResponse(recent, statusCounts, workload(spaceId),
                activities(spaceId, null, null, null),
                new SummaryResponse.Weekly(weekly.weekStart(), weekly.weekEnd(), titles));
    }

    // 최근 활동 더 불러오기
    @Transactional(readOnly = true)
    public List<ActivityResponse> moreActivities(Long spaceId, Member loginMember,
                                                 LocalDateTime before, String beforeType, Long beforeId) {
        spaceAccess.requireMember(spaceId, loginMember);
        return activities(spaceId, before, beforeType, beforeId);
    }

    // 담당자별 미완료 업무 건수와 비율, 많은 순
    private List<SummaryResponse.WorkloadItem> workload(Long spaceId) {
        List<IdCount> rows = taskRepository.countOpenByAssignee(spaceId);
        long total = 0;
        List<Long> memberIds = new ArrayList<>();
        for (IdCount row : rows) {
            total += row.count();
            memberIds.add(row.id());
        }

        // 이름은 한 번에 조회
        Map<Long, String> names = new HashMap<>();
        for (Member member : memberRepository.findAllById(memberIds)) {
            names.put(member.getId(), member.getName());
        }
        Set<Long> current = spaceAccess.memberIds(spaceId);

        List<SummaryResponse.WorkloadItem> result = new ArrayList<>();
        for (IdCount row : rows) {
            int percent = (int) Math.round(row.count() * 100.0 / total);
            result.add(new SummaryResponse.WorkloadItem(names.get(row.id()),
                    !current.contains(row.id()), row.count(), percent));
        }
        result.sort(Comparator.comparingLong(SummaryResponse.WorkloadItem::count).reversed()
                .thenComparing(SummaryResponse.WorkloadItem::name));
        return result;
    }

    /**
     * 최근 활동: 히스토리와 삭제 기록을 시간 내림차순으로 합쳐 20건
     * before·beforeType·beforeId가 있으면 그 항목보다 오래된 것만 (더 불러오기)
     */
    private List<ActivityResponse> activities(Long spaceId, LocalDateTime before, String beforeType, Long beforeId) {
        // 처음이면 지금까지 전부 (방금 같은 초에 저장된 것도 빠지지 않게 1초 뒤까지)
        LocalDateTime until = before == null ? LocalDateTime.now().plusSeconds(1) : before;
        PageRequest limit = PageRequest.of(0, ACTIVITY_FETCH);

        List<ActivityResponse> merged = new ArrayList<>();
        for (TaskHistory history : taskHistoryRepository.findRecent(spaceId, until, limit)) {
            merged.add(ActivityResponse.from(history));
        }
        for (DeletionLog deletion : deletionLogRepository.findRecent(spaceId, until, limit)) {
            merged.add(ActivityResponse.from(deletion));
        }

        // 정렬 기준: 시각 → 종류(히스토리가 앞) → id, 모두 내림차순
        Comparator<ActivityResponse> newestFirst = Comparator.comparing(ActivityResponse::createdAt)
                .thenComparing(a -> "HISTORY".equals(a.type()) ? 1 : 0)
                .thenComparing(ActivityResponse::id)
                .reversed();
        merged.sort(newestFirst);

        // 더 불러오기면 마지막으로 보여 준 항목보다 오래된 것만 남긴다
        List<ActivityResponse> result = new ArrayList<>();
        for (ActivityResponse activity : merged) {
            if (before != null && !isOlder(activity, before, beforeType, beforeId)) {
                continue;
            }
            result.add(activity);
            if (result.size() == ACTIVITY_SIZE) {
                break;
            }
        }
        return result;
    }

    // activity가 기준 항목(before, type, id)보다 오래되었는지
    private boolean isOlder(ActivityResponse activity, LocalDateTime before, String beforeType, Long beforeId) {
        int byTime = activity.createdAt().compareTo(before);
        if (byTime != 0) {
            return byTime < 0;
        }
        int typeRank = "HISTORY".equals(activity.type()) ? 1 : 0;
        int beforeRank = "HISTORY".equals(beforeType) ? 1 : 0;
        if (typeRank != beforeRank) {
            return typeRank < beforeRank;
        }
        return beforeId != null && activity.id() < beforeId;
    }
}
