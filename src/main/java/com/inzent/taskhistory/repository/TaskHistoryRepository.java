package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.TaskHistory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TaskHistoryRepository extends JpaRepository<TaskHistory, Long> {

    // 업무 히스토리: 최신순, 변경자를 함께 가져옴
    @Query("select h from TaskHistory h join fetch h.actor where h.task.id = :taskId order by h.id desc")
    List<TaskHistory> findByTaskId(@Param("taskId") Long taskId);

    // 최근 활동: 최신순(id가 클수록 나중). beforeId가 있으면 그보다 오래된 것만 (개수는 pageable로 자른다)
    @Query("""
            select h from TaskHistory h join fetch h.actor join fetch h.task t
            where t.space.id = :spaceId and (:beforeId is null or h.id < :beforeId)
            order by h.id desc
            """)
    List<TaskHistory> findRecent(@Param("spaceId") Long spaceId, @Param("beforeId") Long beforeId, Pageable pageable);

    // since 이후 완료로 바뀐 업무 수 (같은 업무는 한 번만)
    @Query("""
            select count(distinct h.task.id) from TaskHistory h
            where h.task.space.id = :spaceId
              and h.field = com.inzent.taskhistory.domain.HistoryField.STATUS and h.afterValue = 'DONE'
              and h.createdAt >= :since
            """)
    long countCompletedSince(@Param("spaceId") Long spaceId, @Param("since") LocalDateTime since);

    // 주간보고: 그 주에 완료한 내 업무, 완료한 순서대로
    // 지금도 완료 상태이고, 마지막으로 완료로 바뀐 시각이 그 주 안인 업무 (완료했다가 다시 돌린 업무는 빠진다)
    @Query("""
            select new com.inzent.taskhistory.repository.TaskTitle(t.id, t.title)
            from TaskHistory h join h.task t
            where t.space.id = :spaceId and t.assignee.id = :memberId
              and t.status = com.inzent.taskhistory.domain.TaskStatus.DONE
              and h.field = com.inzent.taskhistory.domain.HistoryField.STATUS and h.afterValue = 'DONE'
            group by t.id, t.title
            having max(h.createdAt) >= :from and max(h.createdAt) < :to
            order by max(h.createdAt)
            """)
    List<TaskTitle> findMyCompletedBetween(@Param("spaceId") Long spaceId, @Param("memberId") Long memberId,
                                           @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Modifying // 한 건씩 조회해서 지우지 않고 delete 쿼리 한 번으로 지운다
    @Query("delete from TaskHistory h where h.task.id = :taskId")
    void deleteByTaskId(@Param("taskId") Long taskId);

    @Modifying
    @Query("delete from TaskHistory h where h.task.id in (select t.id from Task t where t.space.id = :spaceId)")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
