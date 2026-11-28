package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.type.YesNoConverter;

import java.time.LocalDateTime;

// 업무 아래의 하위 작업. 제목, 담당자, 내용(선택), 완료 여부를 가진다
@Entity
@Table(name = "subtasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Subtask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false, updatable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id", nullable = false)
    private Member assignee;

    @Column(nullable = false, length = 200)
    private String title;

    // 선택 항목. 없으면 null
    @Column(columnDefinition = "TEXT")
    private String content;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "is_done", nullable = false, columnDefinition = "ENUM('Y','N')")
    private boolean done;

    // 마지막으로 완료한 시각. 주간보고에서 쓴다. 완료를 풀면 지운다
    private LocalDateTime doneAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Subtask(Task task, Member assignee, String title, String content) {
        this.task = task;
        this.assignee = assignee;
        this.title = title;
        this.content = blankToNull(content);
    }

    public void rename(String title) {
        this.title = title;
    }

    // 내용 수정. 빈 글자를 보내면 지운다
    public void changeContent(String content) {
        this.content = blankToNull(content);
    }

    public void assign(Member assignee) {
        this.assignee = assignee;
    }

    // 완료 체크·해제. 바뀌었으면 true
    public boolean check(boolean done, LocalDateTime now) {
        if (this.done == done) {
            return false;
        }
        this.done = done;
        this.doneAt = done ? now : null;
        return true;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
