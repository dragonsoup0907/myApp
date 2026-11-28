package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.DeletionLog;
import com.inzent.taskhistory.domain.Epic;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Space;
import com.inzent.taskhistory.dto.request.EpicCreateRequest;
import com.inzent.taskhistory.dto.request.EpicUpdateRequest;
import com.inzent.taskhistory.dto.response.EpicResponse;
import com.inzent.taskhistory.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EpicService {

    private final SpaceAccess spaceAccess;
    private final EpicRepository epicRepository;
    private final TaskRepository taskRepository;
    private final MemberRepository memberRepository;
    private final DeletionLogRepository deletionLogRepository;

    // 에픽 목록: 이름 검색, 이름순, 업무 수와 완료 업무 수
    @Transactional(readOnly = true)
    public List<EpicResponse> list(Long spaceId, Member loginMember, String keyword) {
        spaceAccess.requireMember(spaceId, loginMember);

        // 검색어가 비어 있으면 전체
        if (keyword != null && keyword.isBlank()) {
            keyword = null;
        }

        // 에픽별 업무 수, 완료 업무 수를 한 번에 센다
        Map<Long, Long> taskCounts = toMap(taskRepository.countByEpic(spaceId));
        Map<Long, Long> doneCounts = toMap(taskRepository.countDoneByEpic(spaceId));

        List<EpicResponse> result = new ArrayList<>();
        for (Epic epic : epicRepository.search(spaceId, keyword)) {
            result.add(EpicResponse.of(epic, taskCounts.getOrDefault(epic.getId(), 0L),
                    doneCounts.getOrDefault(epic.getId(), 0L)));
        }
        return result;
    }

    // 에픽 등록. 이름은 스페이스 안에서 중복 불가 (대소문자 무시)
    @Transactional
    public EpicResponse create(Long spaceId, Member loginMember, EpicCreateRequest request) {
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        String name = request.name().trim();
        if (epicRepository.existsBySpaceIdAndName(spaceId, name)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EPIC_NAME);
        }
        Epic epic = epicRepository.save(new Epic(space, name, request.description()));
        return EpicResponse.of(epic, 0, 0);
    }

    // 에픽 수정
    @Transactional
    public void update(Long epicId, Member loginMember, EpicUpdateRequest request) {
        Epic epic = findEpic(epicId);
        spaceAccess.requireMember(epic.getSpace().getId(), loginMember);

        // 이름을 바꿀 때만 중복 확인
        String name = request.name() == null ? null : request.name().trim();
        if (name != null && !name.equals(epic.getName())
                && epicRepository.existsBySpaceIdAndName(epic.getSpace().getId(), name)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EPIC_NAME);
        }
        epic.update(name, request.description());
    }

    // 에픽 삭제: 업무가 하나도 없을 때만, 삭제 기록을 남긴다
    @Transactional
    public void delete(Long epicId, Member loginMember) {
        Epic epic = findEpic(epicId);
        spaceAccess.requireMember(epic.getSpace().getId(), loginMember);

        if (taskRepository.existsByEpicId(epicId)) {
            throw new BusinessException(ErrorCode.EPIC_NOT_EMPTY);
        }
        Member actor = memberRepository.findById(loginMember.getId()).orElse(null);
        deletionLogRepository.save(DeletionLog.epic(epic, actor));
        epicRepository.delete(epic);
    }

    // 에픽 조회 (스페이스 포함)
    private Epic findEpic(Long epicId) {
        Epic epic = epicRepository.findWithSpaceById(epicId).orElse(null);
        if (epic == null) {
            throw new BusinessException(ErrorCode.EPIC_NOT_FOUND);
        }
        return epic;
    }

    // group by 결과를 id → 건수 맵으로
    private Map<Long, Long> toMap(List<IdCount> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (IdCount row : rows) {
            map.put(row.id(), row.count());
        }
        return map;
    }
}
