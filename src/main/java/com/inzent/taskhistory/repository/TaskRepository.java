package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    // 상세 조회: 스페이스, 에픽, 작성자, 담당자를 함께 가져옴
    @Query("""
            select t from Task t
            join fetch t.space join fetch t.epic join fetch t.writer join fetch t.assignee
            where t.id = :id
            """)
    Optional<Task> findDetailById(@Param("id") Long id);

    // 업무 목록: 스페이스 안, 검색·필터, 수정일 내림차순
    // 값이 null인 조건은 "(:값 is null or ...)"가 참이 되어 건너뜀
    // 내 업무 = 내가 업무 담당자이거나, 내가 담당자인 하위 작업이 있는 업무
    @Query(value = """
            select t from Task t join fetch t.epic e join fetch t.writer w join fetch t.assignee a
            where t.space.id = :spaceId
              and (:status is null or t.status = :status)
              and (:importance is null or t.importance = :importance)
              and (:epicId is null or e.id = :epicId)
              and (:title is null or t.title like concat('%', :title, '%'))
              and (:writerName is null or w.name like concat('%', :writerName, '%'))
              and (:assigneeName is null or a.name like concat('%', :assigneeName, '%'))
              and (:mineId is null or a.id = :mineId
                   or exists (select 1 from Subtask st where st.task = t and st.assignee.id = :mineId))
            order by t.updatedAt desc, t.id desc
            """,
            countQuery = """
            select count(t) from Task t join t.writer w join t.assignee a
            where t.space.id = :spaceId
              and (:status is null or t.status = :status)
              and (:importance is null or t.importance = :importance)
              and (:epicId is null or t.epic.id = :epicId)
              and (:title is null or t.title like concat('%', :title, '%'))
              and (:writerName is null or w.name like concat('%', :writerName, '%'))
              and (:assigneeName is null or a.name like concat('%', :assigneeName, '%'))
              and (:mineId is null or a.id = :mineId
                   or exists (select 1 from Subtask st where st.task = t and st.assignee.id = :mineId))
            """)
    Page<Task> search(@Param("spaceId") Long spaceId,
                      @Param("status") TaskStatus status,
                      @Param("importance") Importance importance,
                      @Param("epicId") Long epicId,
                      @Param("title") String title,
                      @Param("writerName") String writerName,
                      @Param("assigneeName") String assigneeName,
                      @Param("mineId") Long mineId,
                      Pageable pageable);

    // 보드: 스페이스 안 전체(페이지 없음). 완료는 doneSince 이후 수정분만
    // 마감일 범위(dueFrom~dueTo)를 주면 완료가 아닌 업무만 본다
    @Query("""
            select t from Task t join fetch t.epic e join fetch t.assignee a
            where t.space.id = :spaceId
              and (t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE or t.updatedAt >= :doneSince)
              and (:importance is null or t.importance = :importance)
              and (:epicId is null or e.id = :epicId)
              and (:title is null or t.title like concat('%', :title, '%'))
              and (:mineId is null or a.id = :mineId
                   or exists (select 1 from Subtask st where st.task = t and st.assignee.id = :mineId))
              and (:dueFrom is null or t.dueDate >= :dueFrom)
              and (:dueTo is null or t.dueDate <= :dueTo)
              and ((:dueFrom is null and :dueTo is null) or t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE)
            """)
    List<Task> findForBoard(@Param("spaceId") Long spaceId,
                            @Param("doneSince") LocalDateTime doneSince,
                            @Param("importance") Importance importance,
                            @Param("epicId") Long epicId,
                            @Param("title") String title,
                            @Param("mineId") Long mineId,
                            @Param("dueFrom") LocalDate dueFrom,
                            @Param("dueTo") LocalDate dueTo);

    // 내 업무: 내가 멤버인 모든 스페이스, 완료는 includeDone일 때만, 마감일 순
    @Query(value = """
            select t from Task t join fetch t.space s join fetch t.epic join fetch t.assignee a
            where s.id in (select sm.space.id from SpaceMember sm where sm.member.id = :memberId)
              and (a.id = :memberId
                   or exists (select 1 from Subtask st where st.task = t and st.assignee.id = :memberId))
              and (:includeDone = true or t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE)
            order by t.dueDate, t.id
            """,
            countQuery = """
            select count(t) from Task t
            where t.space.id in (select sm.space.id from SpaceMember sm where sm.member.id = :memberId)
              and (t.assignee.id = :memberId
                   or exists (select 1 from Subtask st where st.task = t and st.assignee.id = :memberId))
              and (:includeDone = true or t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE)
            """)
    Page<Task> findMine(@Param("memberId") Long memberId, @Param("includeDone") boolean includeDone, Pageable pageable);

    // 상태별 건수
    @Query("""
            select new com.inzent.taskhistory.repository.StatusCount(t.status, count(t))
            from Task t where t.space.id = :spaceId group by t.status
            """)
    List<StatusCount> countByStatus(@Param("spaceId") Long spaceId);

    // 담당자별 미완료 업무 건수
    @Query("""
            select new com.inzent.taskhistory.repository.IdCount(t.assignee.id, count(t))
            from Task t
            where t.space.id = :spaceId and t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE
            group by t.assignee.id
            """)
    List<IdCount> countOpenByAssignee(@Param("spaceId") Long spaceId);

    long countBySpaceIdAndCreatedAtGreaterThanEqual(Long spaceId, LocalDateTime since);

    long countBySpaceIdAndUpdatedAtGreaterThanEqual(Long spaceId, LocalDateTime since);

    // 마감 예정: 기간 안에 마감이고 완료가 아닌 업무
    @Query("""
            select count(t) from Task t
            where t.space.id = :spaceId and t.dueDate between :from and :to
              and t.status <> com.inzent.taskhistory.domain.TaskStatus.DONE
            """)
    long countDueBetween(@Param("spaceId") Long spaceId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    // 에픽별 업무 수
    @Query("""
            select new com.inzent.taskhistory.repository.IdCount(t.epic.id, count(t))
            from Task t where t.space.id = :spaceId group by t.epic.id
            """)
    List<IdCount> countByEpic(@Param("spaceId") Long spaceId);

    // 에픽별 완료 업무 수
    @Query("""
            select new com.inzent.taskhistory.repository.IdCount(t.epic.id, count(t))
            from Task t
            where t.space.id = :spaceId and t.status = com.inzent.taskhistory.domain.TaskStatus.DONE
            group by t.epic.id
            """)
    List<IdCount> countDoneByEpic(@Param("spaceId") Long spaceId);

    boolean existsByEpicId(Long epicId);

    long countBySpaceId(Long spaceId);

    // 주간보고: 업무 id 목록으로 담당자와 함께 조회
    @Query("select t from Task t join fetch t.assignee where t.id in :ids")
    List<Task> findWithAssigneeByIdIn(@Param("ids") Collection<Long> ids);

    @Modifying
    @Query("delete from Task t where t.space.id = :spaceId")
    void deleteBySpaceId(@Param("spaceId") Long spaceId);
}
