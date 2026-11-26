package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface RequestRepository extends JpaRepository<Request, Long> {

    // 이 회원에게 해당 종류의 처리 대기(PENDING) 요청이 있는지
    // 메서드 이름대로 where requester.id = ? and type in (?) and status = ? 쿼리가 만들어진다
    boolean existsByRequesterIdAndTypeInAndStatus(Long requesterId, Collection<RequestType> types, RequestStatus status);
}