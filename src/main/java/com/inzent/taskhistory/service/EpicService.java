package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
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

    // 에픽 목록: 이름 검색, 이름순, 업무 수
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public List<EpicResponse> list(Long spaceId, Member loginMember, String keyword) {
        // 멤버인지 확인
        spaceAccess.requireMember(spaceId, loginMember);

        // 검색어가 비어 있으면 전체
        if (keyword != null && keyword.isBlank()) {
            keyword = null;
        }

        // 에픽별 업무 수를 한 번에 세기
        Map<Long, Long> taskCounts = new HashMap<>();
        for (IdCount row : taskRepository.countByEpic(spaceId)) {
            taskCounts.put(row.id(), row.count());
        }
        
        // 검색
        List<EpicResponse> result = new ArrayList<>();
        for (Epic epic : epicRepository.search(spaceId, keyword)) {
            result.add(EpicResponse.of(epic, taskCounts.getOrDefault(epic.getId(), 0L)));
        }
        return result;
    }

    // 에픽 등록.
    @Transactional
    public EpicResponse create(Long spaceId, Member loginMember, EpicCreateRequest request) {
        // 멤버인지 확인
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        
        // 에픽 이름 중복 확인
        String name = request.name().trim();
        if (epicRepository.existsBySpaceIdAndName(spaceId, name)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EPIC_NAME);
        }
        
        // 저장
        Epic epic = epicRepository.save(new Epic(space, name, request.description()));
        return EpicResponse.of(epic, 0);
    }

    // 에픽 수정
    @Transactional
    public void update(Long epicId, Member loginMember, EpicUpdateRequest request) {
        // 에픽 조회
        Epic epic = findEpic(epicId);
        
        // 멤버인지 확인
        spaceAccess.requireMember(epic.getSpace().getId(), loginMember);

        // 이름을 바꿀 때만 중복 확인
        String name = request.name() == null ? null : request.name().trim();
        if (name != null && !name.equals(epic.getName())
                && epicRepository.existsBySpaceIdAndName(epic.getSpace().getId(), name)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EPIC_NAME);
        }
        
        // 에픽 수정
        epic.update(name, request.description());
    }

    // 에픽 삭제: 업무가 하나도 없을 때만 (업무가 에픽 없이 남지 않게)
    @Transactional
    public void delete(Long epicId, Member loginMember) {
        // 에픽 조회
        Epic epic = findEpic(epicId);
        
        // 멤버인지 확인
        spaceAccess.requireMember(epic.getSpace().getId(), loginMember);
        
        // 에픽에 업무가 있는 경우 예외 처리
        if (taskRepository.existsByEpicId(epicId)) {
            throw new BusinessException(ErrorCode.EPIC_NOT_EMPTY);
        }
        
        // 에픽 삭제
        epicRepository.delete(epic);
    }

    // 에픽 조회
    private Epic findEpic(Long epicId) {
        // 에픽 조회
        Epic epic = epicRepository.findById(epicId).orElse(null);

        // 없는 에픽인 경우 예외처리
        if (epic == null) {
            throw new BusinessException(ErrorCode.EPIC_NOT_FOUND);
        }

        return epic;
    }
}
