package com.inzent.taskhistory.repository;

// 업무 번호와 제목 한 줄 (주간보고: 그 주에 완료한 업무)
public record TaskTitle(Long taskId, String title) {
}
