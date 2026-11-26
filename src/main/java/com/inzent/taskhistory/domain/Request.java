package com.inzent.taskhistory.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

// 사용자 요청 (관리자 권한 부여·해제, 팀 변경, 히스토리 삭제). 종류는 type으로 구분한다 (D-14)
@Entity
@Table(name = "requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Request {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requester_id", nullable = false)
    private Member requester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestType type;

    // 팀 변경 요청일 때만 값이 있다
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 50)
    private Team requestedTeam;

    // 히스토리 삭제 요청일 때만 값이 있다
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "history_id")
    private TaskHistory history;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(length = 500)
    private String rejectReason;

    // 처리한 관리자
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private Member decidedBy;

    private LocalDateTime decidedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private Request(Member requester, RequestType type, Team requestedTeam, TaskHistory history, String reason) {
        this.requester = requester;
        this.type = type;
        this.requestedTeam = requestedTeam;
        this.history = history;
        this.reason = reason;
        this.status = RequestStatus.PENDING;
    }

    // 관리자 권한 요청: 부여(ROLE_GRANT) 또는 해제(ROLE_REVOKE)
    public static Request role(Member requester, RequestType type, String reason) {
        return new Request(requester, type, null, null, reason);
    }

    public static Request teamChange(Member requester, Team requestedTeam, String reason) {
        return new Request(requester, RequestType.TEAM_CHANGE, requestedTeam, null, reason);
    }

    public static Request historyDelete(Member requester, TaskHistory history, String reason) {
        return new Request(requester, RequestType.HISTORY_DELETE, null, history, reason);
    }
}