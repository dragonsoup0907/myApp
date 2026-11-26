package com.inzent.taskhistory.domain;

// 업무 수정에서 실제로 바뀐 항목 하나. 히스토리 한 건이 된다
public record FieldChange(HistoryField field, String beforeValue, String afterValue) {
}