package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 히스토리는 수정하지 않는다. 업무를 지우면 함께 지운다
@Entity
@Table(name = "task_histories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 객체를 만들 때 쓰는 기본 생성자. 밖에서 빈 객체를 못 만들게 protected
public class TaskHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 번호는 DB(MySQL AUTO_INCREMENT)가 매긴다
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // 필요할 때만 조회 (기본값 EAGER면 매번 함께 조회돼서 쿼리가 무거워짐)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", nullable = false)
    private Member actor;

    @Enumerated(EnumType.STRING) // 이름으로 저장 (순서 번호로 저장하면 enum 순서를 바꿀 때 데이터가 틀어짐)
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

    @CreationTimestamp // 처음 저장할 때 시각을 자동으로 넣는다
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

    // 생성자 대신 이름 있는 메서드로 만든다. 등록인지 수정인지가 이름으로 드러나고, 필요한 값만 받는다
    public static TaskHistory created(Task task, Member actor) {
        return new TaskHistory(task, actor, HistoryAction.CREATE, null, null, null, null);
    }

    public static TaskHistory updated(Task task, Member actor, HistoryField field,
                                      String beforeValue, String afterValue, String reason) {
        return new TaskHistory(task, actor, HistoryAction.UPDATE, field, beforeValue, afterValue, reason);
    }
}
