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

// 값은 setter 없이 update() 같은 메서드로만 바꾼다. 규칙(사유 필수, 진행도 계산)을 빠뜨리지 않게 한 곳에 모은다
@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 객체를 만들 때 쓰는 기본 생성자. 밖에서 빈 객체를 못 만들게 protected
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 번호는 DB(MySQL AUTO_INCREMENT)가 매긴다
    private Long id;

    // 동시 수정 확인용. 다른 사람이 먼저 바꿨으면 저장할 때 실패한다
    @Version
    @Column(nullable = false)
    private int version;

    // 등록할 때 정하고 바꾸지 않는다
    @ManyToOne(fetch = FetchType.LAZY) // 필요할 때만 조회 (기본값 EAGER면 매번 함께 조회돼서 쿼리가 무거워짐)
    @JoinColumn(name = "space_id", nullable = false, updatable = false)
    private Space space;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "epic_id", nullable = false)
    private Epic epic;

    // 만든 사람. 바뀌지 않는다
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id", nullable = false, updatable = false)
    private Member writer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id", nullable = false)
    private Member assignee;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING) // 이름으로 저장 (순서 번호로 저장하면 enum 순서를 바꿀 때 데이터가 틀어짐)
    @Column(nullable = false)
    private Importance importance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    // 직접 입력하지 않는다. 하위 작업이 없고 완료가 아니면 null (null을 담으려고 int가 아닌 Integer)
    @JdbcTypeCode(SqlTypes.TINYINT) // DB 칼럼이 TINYINT라서 맞춘다 (validate 통과)
    private Integer progress;

    @Column(nullable = false)
    private LocalDate dueDate;

    @CreationTimestamp // 처음 저장할 때 시각을 자동으로 넣는다
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp // 바뀐 내용을 저장할 때 시각을 자동으로 바꾼다 (목록 정렬 기준)
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // 등록: 대기중, 진행도 없음
    public Task(Space space, Epic epic, Member writer, Member assignee,
                String title, String content, Importance importance, LocalDate dueDate) {
        this.space = space;
        this.epic = epic;
        this.writer = writer;
        this.assignee = assignee;
        this.title = title;
        this.content = content;
        this.importance = importance;
        this.dueDate = dueDate;
        this.status = TaskStatus.WAITING;
    }

    /**
     * 업무 수정. null인 항목은 보내지 않은 것으로 보고 그대로 둔다
     * 진행도는 바뀐 상태와 하위 작업 건수로 다시 계산하고, 실제로 바뀐 항목만 돌려준다
     */
    public List<FieldChange> update(String title, String content, Importance importance, LocalDate dueDate,
                                    TaskStatus status, Epic epic, Member assignee, String reason,
                                    int subtaskTotal, int subtaskDone) {
        // 1. 마감일을 바꾸면 사유 필수
        boolean dueDateChanged = dueDate != null && !dueDate.equals(this.dueDate);
        if (dueDateChanged && (reason == null || reason.isBlank())) {
            throw new BusinessException(ErrorCode.REASON_REQUIRED);
        }

        // 2. 바뀐 항목만 반영하고 목록으로 돌려준다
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
        if (epic != null && !epic.getId().equals(this.epic.getId())) {
            changes.add(new FieldChange(HistoryField.EPIC, this.epic.getName(), epic.getName()));
            this.epic = epic;
        }
        if (assignee != null && !assignee.getId().equals(this.assignee.getId())) {
            changes.add(new FieldChange(HistoryField.ASSIGNEE, this.assignee.getName(), assignee.getName()));
            this.assignee = assignee;
        }

        // 3. 상태를 바꾸고 진행도를 다시 계산
        TaskStatus newStatus = this.status;
        if (status != null) {
            newStatus = status;
        }
        changeStatusAndProgress(newStatus, subtaskTotal, subtaskDone, changes);
        return changes;
    }

    /**
     * 하위 작업이 바뀐 뒤 진행도와 상태를 다시 맞춘다. 바뀐 항목만 돌려준다
     * 상태 자동 변경은 대기중·진행중·완료 사이에서만 일어난다
     */
    public List<FieldChange> applySubtaskChange(SubtaskChange change, int subtaskTotal, int subtaskDone) {
        boolean allDone = subtaskTotal > 0 && subtaskDone == subtaskTotal;
        TaskStatus newStatus = this.status;

        // 하위 작업이 모두 끝나면 업무도 완료
        if ((change == SubtaskChange.DONE || change == SubtaskChange.DELETED) && allDone) {
            newStatus = TaskStatus.DONE;
        }

        // 대기중 업무의 하위 작업을 처음 완료하면 진행중
        else if (change == SubtaskChange.DONE && this.status == TaskStatus.WAITING) {
            newStatus = TaskStatus.IN_PROGRESS;
        }

        // 완료된 업무에 할 일이 다시 생기면 진행중
        else if ((change == SubtaskChange.ADDED || change == SubtaskChange.UNDONE) && this.status == TaskStatus.DONE) {
            newStatus = TaskStatus.IN_PROGRESS;
        }

        List<FieldChange> changes = new ArrayList<>();
        changeStatusAndProgress(newStatus, subtaskTotal, subtaskDone, changes);
        return changes;
    }

    // 상태를 정하고, 그 상태와 하위 작업 건수로 진행도를 다시 계산한다
    // 진행도는 자동 계산 값이라 바뀐 항목(히스토리)에는 넣지 않고, 상태 변경만 changes에 넣는다
    private void changeStatusAndProgress(TaskStatus newStatus, int subtaskTotal, int subtaskDone,
                                         List<FieldChange> changes) {
        this.progress = progressOf(newStatus, subtaskTotal, subtaskDone);
        if (newStatus != this.status) {
            changes.add(new FieldChange(HistoryField.STATUS, this.status.name(), newStatus.name()));
            this.status = newStatus;
        }
    }

    // 진행도: 완료면 100, 하위 작업이 있으면 완료 비율, 없으면 없음
    private static Integer progressOf(TaskStatus status, int subtaskTotal, int subtaskDone) {
        if (status == TaskStatus.DONE) {
            return 100;
        }
        if (subtaskTotal > 0) {
            return (int) Math.round(subtaskDone * 100.0 / subtaskTotal);
        }
        return null;
    }

    // D-day
    public String dDay(LocalDate today) {
        // 완료는 표시 안함
        if (status == TaskStatus.DONE) {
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
