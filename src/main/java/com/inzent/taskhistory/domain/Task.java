package com.inzent.taskhistory.domain;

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

@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 작성자 = 담당자 (D-01). 필요할 때만 조회한다
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id", nullable = false)
    private Member writer;

    // 등록할 때 작성자의 팀으로 정하고 바꾸지 않는다 (D-03)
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

    // 값이 있으면 삭제(숨김)된 업무 (D-10)
    private LocalDateTime deletedAt;

    // 등록: 팀은 작성자의 팀, 대기중, 진행도 0 (TSK-04)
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
}