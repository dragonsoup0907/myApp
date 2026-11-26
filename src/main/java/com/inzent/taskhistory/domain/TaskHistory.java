package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.type.YesNoConverter;

import java.time.LocalDateTime;

// 히스토리는 수정하지 않는다. 숨김 처리만 가능
@Entity
@Table(name = "task_histories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TaskHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", nullable = false)
    private Member actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HistoryAction action;

    // UPDATE일 때만 값이 있다
    @Enumerated(EnumType.STRING)
    private HistoryField field;

    @Column(columnDefinition = "TEXT")
    private String beforeValue;

    @Column(columnDefinition = "TEXT")
    private String afterValue;

    @Column(length = 500)
    private String reason;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "is_hidden", nullable = false, columnDefinition = "ENUM('Y','N')")
    private boolean hidden;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private TaskHistory(Task task, Member actor, HistoryAction action, HistoryField field,
                        String beforeValue, String afterValue, String reason) {
        this.task = task;
        this.actor = actor;
        this.action = action;
        this.field = field;
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
        this.reason = reason;
    }

    public static TaskHistory created(Task task, Member actor) {
        return new TaskHistory(task, actor, HistoryAction.CREATE, null, null, null, null);
    }

    public static TaskHistory updated(Task task, Member actor, HistoryField field,
                                      String beforeValue, String afterValue, String reason) {
        return new TaskHistory(task, actor, HistoryAction.UPDATE, field, beforeValue, afterValue, reason);
    }

    public static TaskHistory deleted(Task task, Member actor) {
        return new TaskHistory(task, actor, HistoryAction.DELETE, null, null, null, null);
    }

    // 히스토리 삭제 요청 승인에서 호출. 업무 값은 바꾸지 않는다
    public void hide() {
        this.hidden = true;
    }
}