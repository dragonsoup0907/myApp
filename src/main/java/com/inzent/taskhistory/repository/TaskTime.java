package com.inzent.taskhistory.repository;

import java.time.LocalDateTime;

// 업무별 시각 한 줄 (예: 마지막으로 완료된 시각)
public record TaskTime(Long taskId, LocalDateTime time) {
}
