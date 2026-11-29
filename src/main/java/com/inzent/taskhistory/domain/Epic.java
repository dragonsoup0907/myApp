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
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 객체를 만들 때 쓰는 기본 생성자. 밖에서 빈 객체를 못 만들게 protected
public class Epic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 번호는 DB(MySQL AUTO_INCREMENT)가 매긴다
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // 필요할 때만 조회 (기본값 EAGER면 매번 함께 조회돼서 쿼리가 무거워짐)
    @JoinColumn(name = "space_id", nullable = false, updatable = false)
    private Space space;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 1000)
    private String description;

    @CreationTimestamp // 처음 저장할 때 시각을 자동으로 넣는다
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
