package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;
import com.inzent.taskhistory.domain.Team;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {
    // 상세 조회: 작성자를 함께 가져온다
    @Query("select t from Task t join fetch t.writer where t.id = :id")
    Optional<Task> findWithWriterById(@Param("id") Long id);

    // 업무 목록: 삭제 제외, 팀 필터, 검색·필터, 수정일 내림차순
    // 값이 null인 조건은 "(:값 is null or ...)"가 참이 되어 건너뛴다 (관리자는 team = null → 전체 팀)
    @Query(value = """
            select t from Task t join fetch t.writer m
            where t.deletedAt is null
              and (:team is null or t.team = :team)
              and (:status is null or t.status = :status)
              and (:importance is null or t.importance = :importance)
              and (:title is null or t.title like concat('%', :title, '%'))
              and (:writerName is null or m.name like concat('%', :writerName, '%'))
            order by t.updatedAt desc
            """,
            countQuery = """
            select count(t) from Task t join t.writer m
            where t.deletedAt is null
              and (:team is null or t.team = :team)
              and (:status is null or t.status = :status)
              and (:importance is null or t.importance = :importance)
              and (:title is null or t.title like concat('%', :title, '%'))
              and (:writerName is null or m.name like concat('%', :writerName, '%'))
            """)
    Page<Task> search(@Param("team") Team team,
                      @Param("status") TaskStatus status,
                      @Param("importance") Importance importance,
                      @Param("title") String title,
                      @Param("writerName") String writerName,
                      Pageable pageable);
}
