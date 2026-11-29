package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Subtask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubtaskRepository extends JpaRepository<Subtask, Long> {

    // 업무의 하위 작업: 등록 순서, 담당자를 함께 가져옴
    @Query("select s from Subtask s join fetch s.assignee where s.task.id = :taskId order by s.id")
    List<Subtask> findByTaskId(@Param("taskId") Long taskId);

    // 다른 업무의 하위 작업 id로 고치지 못하게 업무 id도 함께 확인
    @Query("select s from Subtask s join fetch s.assignee where s.id = :id and s.task.id = :taskId")
    Optional<Subtask> findByIdAndTaskId(@Param("id") Long id, @Param("taskId") Long taskId);

    long countByTaskId(Long taskId);

    long countByTaskIdAndDone(Long taskId, boolean done);

    // 업무별 전체 하위 작업 수
    @Query("""
            select new com.inzent.taskhistory.repository.IdCount(s.task.id, count(s))
            from Subtask s where s.task.id in :taskIds group by s.task.id
            """)
    List<IdCount> countByTaskIds(@Param("taskIds") Collection<Long> taskIds);

    // 업무별 완료한 하위 작업 수
    @Query("""
            select new com.inzent.taskhistory.repository.IdCount(s.task.id, count(s))
            from Subtask s where s.task.id in :taskIds and s.done = true group by s.task.id
            """)
    List<IdCount> countDoneByTaskIds(@Param("taskIds") Collection<Long> taskIds);

    // 업무들의 완료한 하위 작업 (주간보고)
    @Query("select s from Subtask s where s.task.id in :taskIds and s.done = true order by s.id")
    List<Subtask> findDoneByTaskIds(@Param("taskIds") Collection<Long> taskIds);

    // 업무들의 미완료 하위 작업 (차주 계획)
    @Query("select s from Subtask s where s.task.id in :taskIds and s.done = false order by s.id")
    List<Subtask> findOpenByTaskIds(@Param("taskIds") Collection<Long> taskIds);

    // 기간 안에 마감인 남의 미완료 업무 안에서 내가 맡은 미완료 하위 작업과 그 업무 (차주 계획)
    @Query("""
            select s from Subtask s join fetch s.task t
            where t.space.id = :spaceId and s.assignee.id = :assigneeId and s.done = false
              and t.assignee.id <> :assigneeId
              and t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE
              and t.dueDate between :from and :to
            order by t.dueDate, t.id, s.id
            """)
    List<Subtask> findOpenInOthersTasks(@Param("spaceId") Long spaceId, @Param("assigneeId") Long assigneeId,
                                        @Param("from") LocalDate from, @Param("to") LocalDate to);

    // 기간 안에 완료한 하위 작업과 그 업무 (주간보고): 내가 맡은 하위 작업, 또는 내가 담당자인 업무의 하위 작업
    @Query("""
            select s from Subtask s join fetch s.task t join fetch t.assignee ta join fetch s.assignee a
            where t.space.id = :spaceId and s.done = true
              and s.doneAt >= :from and s.doneAt < :to
              and (a.id = :memberId or ta.id = :memberId)
            order by s.doneAt, s.id
            """)
    List<Subtask> findDoneBetween(@Param("spaceId") Long spaceId, @Param("memberId") Long memberId,
                                  @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select count(s) from Subtask s where s.task.space.id = :spaceId")
    long countBySpaceId(@Param("spaceId") Long spaceId);

    @Modifying // 한 건씩 조회해서 지우지 않고 delete 쿼리 한 번으로 지운다
    @Query("delete from Subtask s where s.task.id = :taskId")
    void deleteByTaskId(@Param("taskId") Long taskId);

    @Modifying
    @Query("delete from Subtask s where s.task.id in (select t.id from Task t where t.space.id = :spaceId)")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
