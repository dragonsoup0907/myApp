package com.inzent.taskhistory.domain;

// 진행도·상태를 다시 계산하게 만드는 하위 작업 변화
public enum SubtaskChange {
    ADDED, DONE, UNDONE, DELETED
}
