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

    // DB의 'Y'/'N'을 boolean으로 바꾼다 (I-08)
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
}