package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 업무·에픽을 지운 기록. 지운 대상은 영구 삭제되므로 제목만 남긴다. 수정하지 않는다
@Entity
@Table(name = "deletion_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeletionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeletionTarget targetType;

    @Column(nullable = false, length = 200)
    private String title;

    // 업무를 지웠을 때만 값이 있다
    @Column(length = 100)
    private String epicName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by", nullable = false)
    private Member deletedBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime deletedAt;

    private DeletionLog(Space space, DeletionTarget targetType, String title, String epicName, Member deletedBy) {
        this.space = space;
        this.targetType = targetType;
        this.title = title;
        this.epicName = epicName;
        this.deletedBy = deletedBy;
    }

    public static DeletionLog task(Task task, Member deletedBy) {
        return new DeletionLog(task.getSpace(), DeletionTarget.TASK, task.getTitle(), task.getEpic().getName(), deletedBy);
    }

    public static DeletionLog epic(Epic epic, Member deletedBy) {
        return new DeletionLog(epic.getSpace(), DeletionTarget.EPIC, epic.getName(), null, deletedBy);
    }
}
