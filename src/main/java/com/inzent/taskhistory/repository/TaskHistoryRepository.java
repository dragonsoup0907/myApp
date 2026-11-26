package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.TaskHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskHistoryRepository extends JpaRepository<TaskHistory, Long> {
}