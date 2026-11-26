package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long>, TaskRepositoryCustom {
    // 상세 조회: 작성자를 함께 가져온다
    @Query("select t from Task t join fetch t.writer where t.id = :id")
    Optional<Task> findWithWriterById(@Param("id") Long id);
}