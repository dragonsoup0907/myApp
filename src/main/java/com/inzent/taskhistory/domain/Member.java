package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA가 객체를 만들 때 쓰는 기본 생성자. 밖에서 빈 객체를 못 만들게 protected
public class Member {

    // 비밀번호를 계속 대입해 보는 공격을 막기 위해 5번 틀리면 15분 잠근다
    private static final int MAX_LOGIN_FAIL = 5;
    private static final long LOCK_MINUTES = 15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 번호는 DB(MySQL AUTO_INCREMENT)가 매긴다
    private Long id;

    @Column(name = "pwd", nullable = false) // DB 칼럼 이름이 pwd라서 지정 (필드 이름은 뜻이 분명한 password)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    // 로그인 아이디. 소문자로 저장한다
    @Column(nullable = false, unique = true)
    private String email;

    @JdbcTypeCode(SqlTypes.TINYINT) // DB 칼럼이 TINYINT라서 맞춘다 (validate 통과)
    @Column(nullable = false)
    private int loginFailCount;

    private LocalDateTime lockedAt;

    @CreationTimestamp // 처음 저장할 때 시각을 자동으로 넣는다
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Member(String password, String name, String email) {
        this.password = password;
        this.name = name;
        this.email = email;
    }

    // 잠긴 지 15분이 지나지 않았으면 잠긴 상태
    public boolean isLocked(LocalDateTime now) {
        return lockedAt != null && lockedAt.plusMinutes(LOCK_MINUTES).isAfter(now);
    }

    // 잠긴 지 15분이 지났으면 잠금을 풀고 실패 횟수를 0으로 (로그인 시도 전에 호출)
    public void releaseExpiredLock(LocalDateTime now) {
        if (lockedAt != null && !isLocked(now)) {
            clearLoginFailure();
        }
    }

    // 실패 횟수 +1, 5회가 되면 잠금 시각 기록
    public void loginFailed(LocalDateTime now) {
        loginFailCount++;
        if (loginFailCount >= MAX_LOGIN_FAIL) {
            lockedAt = now;
        }
    }

    // 로그인 성공에서 호출
    public void clearLoginFailure() {
        loginFailCount = 0;
        lockedAt = null;
    }

    // 개인정보 수정: 보낸 항목만 바꾼다 (null이면 그대로)
    public void updateProfile(String name, String email) {
        if (name != null) {
            this.name = name;
        }
        if (email != null) {
            this.email = email;
        }
    }

    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }
}
