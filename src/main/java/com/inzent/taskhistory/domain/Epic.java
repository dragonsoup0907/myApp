package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 업무를 묶는 주제. 담당자·상태는 없다
@Entity
@Table(name = "epics")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Epic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "space_id", nullable = false, updatable = false)
    private Space space;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Epic(Space space, String name, String description) {
        this.space = space;
        this.name = name;
        this.description = blankToNull(description);
    }

    // 수정: null인 항목은 그대로 둔다. 설명을 빈 글자로 보내면 지운다
    public void update(String name, String description) {
        if (name != null) {
            this.name = name;
        }
        if (description != null) {
            this.description = blankToNull(description);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
