package com.inzent.taskhistory.repository;

// 담당자별 건수 한 줄: 담당자 번호, 이름, 건수 (팀 업무량)
public record AssigneeCount(Long id, String name, long count) {
}
