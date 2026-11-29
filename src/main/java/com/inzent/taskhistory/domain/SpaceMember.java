package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 스페이스 멤버 한 명. 주인도 한 행으로 들어간다
@Entity
@Table(name = "space_members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 객체를 만들 때 쓰는 기본 생성자. 밖에서 빈 객체를 못 만들게 protected
public class SpaceMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 번호는 DB(MySQL AUTO_INCREMENT)가 매긴다
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // 필요할 때만 조회 (기본값 EAGER면 매번 함께 조회돼서 쿼리가 무거워짐)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @CreationTimestamp // 처음 저장할 때 시각을 자동으로 넣는다
    @Column(nullable = false, updatable = false)
    private LocalDateTime joinedAt;

    public SpaceMember(Space space, Member member) {
        this.space = space;
        this.member = member;
    }
}
