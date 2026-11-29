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

    long countByTaskId(Long taskId);

    // 최근 활동: before 이전(같은 시각 포함) 것을 최신순으로 (개수는 pageable로 자른다)
    @Query("""
            select h from TaskHistory h join fetch h.actor join fetch h.task t
            where t.space.id = :spaceId and h.createdAt <= :before
            order by h.createdAt desc, h.id desc
            """)
    List<TaskHistory> findRecent(@Param("spaceId") Long spaceId, @Param("before") LocalDateTime before,
                                 Pageable pageable);

    // since 이후 완료로 바뀐 업무 수 (같은 업무는 한 번만)
    @Query("""
            select count(distinct h.task.id) from TaskHistory h
            where h.task.space.id = :spaceId
              and h.field = com.inzent.taskhistory.domain.HistoryField.STATUS and h.afterValue = 'DONE'
              and h.createdAt >= :since
            """)
    long countCompletedSince(@Param("spaceId") Long spaceId, @Param("since") LocalDateTime since);

    // 업무별 마지막으로 완료로 바뀐 시각이 기간 안인 것 (주간보고)
    @Query("""
            select new com.inzent.taskhistory.repository.TaskTime(h.task.id, max(h.createdAt))
            from TaskHistory h
            where h.task.space.id = :spaceId
              and h.field = com.inzent.taskhistory.domain.HistoryField.STATUS and h.afterValue = 'DONE'
            group by h.task.id
            having max(h.createdAt) >= :from and max(h.createdAt) < :to
            """)
    List<TaskTime> findLastCompletedBetween(@Param("spaceId") Long spaceId,
                                            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Modifying // 한 건씩 조회해서 지우지 않고 delete 쿼리 한 번으로 지운다
    @Query("delete from TaskHistory h where h.task.id = :taskId")
    void deleteByTaskId(@Param("taskId") Long taskId);

    @Modifying
    @Query("delete from TaskHistory h where h.task.id in (select t.id from Task t where t.space.id = :spaceId)")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
