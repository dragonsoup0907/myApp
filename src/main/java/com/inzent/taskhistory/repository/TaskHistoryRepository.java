package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.TaskHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskHistoryRepository extends JpaRepository<TaskHistory, Long> {

    // 숨김 제외, 최신순, 변경자를 함께 가져온다
    @Query("select h from TaskHistory h join fetch h.actor " +
            "where h.task.id = :taskId and h.hidden = false order by h.id desc")
    List<TaskHistory> findVisibleByTaskId(@Param("taskId") Long taskId);
}