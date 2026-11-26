package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {
}