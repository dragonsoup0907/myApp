package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.TaskSearchCondition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskRepositoryCustom {

    Page<Task> search(TaskSearchCondition condition, Team team, Pageable pageable);
}