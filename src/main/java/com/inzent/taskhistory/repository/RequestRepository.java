package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface RequestRepository extends JpaRepository<Request, Long> {

    // 이 회원에게 해당 종류의 처리 대기(PENDING) 요청이 있는지
    boolean existsByRequesterIdAndTypeInAndStatus(Long requesterId, Collection<RequestType> types, RequestStatus status);

    // 이 히스토리에 처리 대기(PENDING) 중인 삭제 요청이 있는지
    boolean existsByHistoryIdAndStatus(Long historyId, RequestStatus status);
}