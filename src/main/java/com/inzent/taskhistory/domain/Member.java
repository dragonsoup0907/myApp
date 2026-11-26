package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.YesNoConverter;

import java.time.LocalDateTime;

@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {

    private static final int MAX_LOGIN_FAIL = 5;
    private static final long LOCK_MINUTES = 15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String employeeNo;

    @Column(name = "pwd", nullable = false)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    // DB 칼럼이 VARCHAR라서 MySQL ENUM이 아닌 문자열로 매핑한다
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 50)
    private Team team;

    // DB의 'Y'/'N'을 boolean으로 바꾼다
    @Convert(converter = YesNoConverter.class)
    @Column(name = "is_admin", nullable = false, columnDefinition = "ENUM('Y','N')")
    private boolean admin;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int loginFailCount;

    private LocalDateTime lockedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Member(String employeeNo, String password, String name, String email, Team team) {
        this.employeeNo = employeeNo;
        this.password = password;
        this.name = name;
        this.email = email;
        this.team = team;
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

    // 로그인 성공, 관리자 잠금 해제에서 호출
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

    // 요청 승인에서 호출
    public void grantAdmin() {
        this.admin = true;
    }

    public void revokeAdmin() {
        this.admin = false;
    }

    // 기존 업무의 팀은 바뀌지 않는다
    public void changeTeam(Team team) {
        this.team = team;
    }
}