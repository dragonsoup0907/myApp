package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.TaskStatus;

// 상태별 업무 건수
public record StatusCount(TaskStatus status, long count) {
}
