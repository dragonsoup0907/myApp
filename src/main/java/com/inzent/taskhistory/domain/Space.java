package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 업무를 함께 보는 단위. 만든 사람이 주인이 되고, 주인이 멤버를 초대한다
@Entity
@Table(name = "spaces")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Space {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private Member owner;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Space(String name, Member owner) {
        this.name = name;
        this.owner = owner;
    }

    // 주인인지 확인. 프록시의 id만 보므로 회원을 따로 조회하지 않는다
    public boolean isOwner(Long memberId) {
        return owner.getId().equals(memberId);
    }

    public void rename(String name) {
        this.name = name;
    }

    // 주인 넘기기. 멤버인지는 서비스에서 확인한다
    public void changeOwner(Member newOwner) {
        this.owner = newOwner;
    }
}
