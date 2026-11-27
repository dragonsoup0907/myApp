package com.inzent.taskhistory.domain;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 작성자 = 담당자. 필요할 때만 조회한다
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id", nullable = false)
    private Member writer;

    // 등록할 때 작성자의 팀으로 정하고 바꾸지 않는다
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 50, updatable = false)
    private Team team;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Importance importance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int progress;

    @Column(nullable = false)
    private LocalDate dueDate;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // 값이 있으면 삭제(숨김)된 업무
    private LocalDateTime deletedAt;

    // 등록: 팀은 작성자의 팀, 대기중, 진행도 0
    public Task(Member writer, String title, String content, Importance importance, LocalDate dueDate) {
        this.writer = writer;
        this.team = writer.getTeam();
        this.title = title;
        this.content = content;
        this.importance = importance;
        this.dueDate = dueDate;
        this.status = TaskStatus.WAITING;
        this.progress = 0;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    // 삭제(숨김): 작성자는 대기중일 때만, 관리자는 언제든
    public void delete(boolean byAdmin, LocalDateTime now) {
        if (!byAdmin && status != TaskStatus.WAITING) {
            throw new BusinessException(ErrorCode.TASK_NOT_DELETABLE);
        }
        this.deletedAt = now;
    }

    /**
     * 업무 수정. null인 항목은 보내지 않은 것으로 보고 그대로 둔다
     * 값이 실제로 바뀐 항목만, 자동으로 바뀐 진행도·상태까지 포함해 돌려준다
     */
    public List<FieldChange> update(String title, String content, Importance importance, LocalDate dueDate,
                                    Integer progress, TaskStatus status, String reason) {
        // 1. 데이터 정합서 맞추기
        // 최신 진행도
        int newProgress = this.progress;
        if (progress != null) {
            newProgress = progress;
        }

        // 최신 상태
        TaskStatus newStatus = this.status;
        if (status != null) {
            newStatus = status;
        }

        // 완료로 바꾸고 진행도를 수정안한 경우 - 진행도 100으로 변경
        if (status == TaskStatus.DONE && progress == null) {
            newProgress = 100;
        }

        // 진행도 100으로 바꾸고 상태를 수정안한경우 - 상태 완료로 수정
        if (progress != null && progress == 100 && status == null) {
            newStatus = TaskStatus.DONE;
        }

        // 완료된 업무의 진행도만 낮춘 경우 - 상태 진행으로 수정
        if (progress != null && progress < 100 && status == null && this.status == TaskStatus.DONE) {
            newStatus = TaskStatus.IN_PROGRESS;
        }

        // 대기중 업무의 진행도만 올린 경우 - 상태 진행으로 수정
        if (progress != null && progress > 0 && progress < 100 && status == null && this.status == TaskStatus.WAITING) {
            newStatus = TaskStatus.IN_PROGRESS;
        }

        // 진행도 100이면 상태가 완료여야 됨
        if ((newProgress == 100) != (newStatus == TaskStatus.DONE)) {
            throw new BusinessException(ErrorCode.INVALID_PROGRESS_STATUS);
        }

        // 2. 진행도를 낮추거나 마감일을 바꾸면 사유 필수
        boolean dueDateChanged = dueDate != null && !dueDate.equals(this.dueDate);
        if ((newProgress < this.progress || dueDateChanged) && (reason == null || reason.isBlank())) {
            throw new BusinessException(ErrorCode.REASON_REQUIRED);
        }

        // 3. 실제로 바뀐 항목만 반영하고 목록으로 돌려준다
        List<FieldChange> changes = new ArrayList<>();
        if (title != null && !title.equals(this.title)) {
            changes.add(new FieldChange(HistoryField.TITLE, this.title, title));
            this.title = title;
        }
        if (content != null && !content.equals(this.content)) {
            changes.add(new FieldChange(HistoryField.CONTENT, this.content, content));
            this.content = content;
        }
        if (importance != null && importance != this.importance) {
            changes.add(new FieldChange(HistoryField.IMPORTANCE, this.importance.name(), importance.name()));
            this.importance = importance;
        }
        if (dueDateChanged) {
            changes.add(new FieldChange(HistoryField.DUE_DATE, this.dueDate.toString(), dueDate.toString()));
            this.dueDate = dueDate;
        }
        if (newProgress != this.progress) {
            changes.add(new FieldChange(HistoryField.PROGRESS, String.valueOf(this.progress), String.valueOf(newProgress)));
            this.progress = newProgress;
        }
        if (newStatus != this.status) {
            changes.add(new FieldChange(HistoryField.STATUS, this.status.name(), newStatus.name()));
            this.status = newStatus;
        }
        return changes;
    }

    // D-day
    public String dDay(LocalDate today) {
        // 완료 취소는 표시 안함
        if (status == TaskStatus.DONE || status == TaskStatus.CANCELED) {
            return null;
        }

        // D-day 계산
        long days = ChronoUnit.DAYS.between(today, dueDate);

        // 1일 이상 남은 경우
        if (days > 0) {
            return "D-" + days;
        }

        // D-day
        else if (days == 0) {
            return "D-Day";
        }

        // delay
        return "delay";
    }
}