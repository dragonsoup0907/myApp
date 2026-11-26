package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface RequestRepository extends JpaRepository<Request, Long> {

    // 요청 목록 (관리자): 요청 상태·종류 필터, 최신순. 요청자와 처리자를 함께 가져온다
    // 값이 null인 조건은 "(:값 is null or ...)"가 참이 되어 건너뛴다
    @Query(value = """
            select r from Request r
            join fetch r.requester
            left join fetch r.decidedBy
            where (:status is null or r.status = :status)
              and (:type is null or r.type = :type)
            order by r.id desc
            """,
            countQuery = """
            select count(r) from Request r
            where (:status is null or r.status = :status)
              and (:type is null or r.type = :type)
            """)
    Page<Request> search(@Param("status") RequestStatus status,
                         @Param("type") RequestType type,
                         Pageable pageable);

    // 이 회원에게 해당 종류의 처리 대기(PENDING) 요청이 있는지
    boolean existsByRequesterIdAndTypeInAndStatus(Long requesterId, Collection<RequestType> types, RequestStatus status);

    // 이 히스토리에 처리 대기(PENDING) 중인 삭제 요청이 있는지
    boolean existsByHistoryIdAndStatus(Long historyId, RequestStatus status);

    // 내 요청 내역: 본인 요청만, 최신순. 처리자 이름을 함께 가져온다
    @Query(value = "select r from Request r left join fetch r.decidedBy " +
            "where r.requester.id = :requesterId order by r.id desc",
            countQuery = "select count(r) from Request r where r.requester.id = :requesterId")
    Page<Request> findMyRequests(@Param("requesterId") Long requesterId, Pageable pageable);

    // 요청 상세: 요청자, 처리자, 대상 히스토리와 그 업무를 함께 가져온다
    @Query("select r from Request r join fetch r.requester left join fetch r.decidedBy " +
            "left join fetch r.history h left join fetch h.task where r.id = :id")
    Optional<Request> findDetailById(@Param("id") Long id);

    // 승인·거절: PENDING일 때만 바꾼다. 바뀐 행 수를 돌려준다 (0이면 이미 처리됨)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Request r set r.status = :status, r.decidedBy = :decidedBy, r.decidedAt = :decidedAt, " +
            "r.rejectReason = :rejectReason where r.id = :id and r.status = :pending")
    int decide(@Param("id") Long id,
               @Param("status") RequestStatus status,
               @Param("decidedBy") Member decidedBy,
               @Param("decidedAt") LocalDateTime decidedAt,
               @Param("rejectReason") String rejectReason,
               @Param("pending") RequestStatus pending);
}