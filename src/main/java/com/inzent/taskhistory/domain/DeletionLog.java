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
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 객체를 만들 때 쓰는 기본 생성자. 밖에서 빈 객체를 못 만들게 protected
public class DeletionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 번호는 DB(MySQL AUTO_INCREMENT)가 매긴다
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // 필요할 때만 조회 (기본값 EAGER면 매번 함께 조회돼서 쿼리가 무거워짐)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @Enumerated(EnumType.STRING) // 이름으로 저장 (순서 번호로 저장하면 enum 순서를 바꿀 때 데이터가 틀어짐)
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

    @CreationTimestamp // 처음 저장할 때 시각을 자동으로 넣는다
    @Column(nullable = false, updatable = false)
    private LocalDateTime deletedAt;

    private DeletionLog(Space space, DeletionTarget targetType, String title, String epicName, Member deletedBy) {
        this.space = space;
        this.targetType = targetType;
        this.title = title;
        this.epicName = epicName;
        this.deletedBy = deletedBy;
    }

    // 업무 삭제 기록, 에픽 삭제 기록을 이름으로 구분해서 만든다
    public static DeletionLog task(Task task, Member deletedBy) {
        return new DeletionLog(task.getSpace(), DeletionTarget.TASK, task.getTitle(), task.getEpic().getName(), deletedBy);
    }

    public static DeletionLog epic(Epic epic, Member deletedBy) {
        return new DeletionLog(epic.getSpace(), DeletionTarget.EPIC, epic.getName(), null, deletedBy);
    }
}
