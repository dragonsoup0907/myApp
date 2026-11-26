package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.QMember;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;
import com.inzent.taskhistory.dto.RequestSearchCondition;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static com.inzent.taskhistory.domain.QRequest.request;

// RequestRepository의 QueryDSL 구현 (I-35)
@RequiredArgsConstructor
public class RequestRepositoryImpl implements RequestRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    // API-18 요청 목록: 요청현황·요청타입 필터, 최신순 (REQ-02)
    @Override
    public Page<Request> search(RequestSearchCondition condition, Pageable pageable) {
        // 요청자와 처리자가 둘 다 Member라서 별칭을 따로 만든다
        QMember requester = new QMember("requester");
        QMember decidedBy = new QMember("decidedBy");

        List<Request> content = queryFactory
                .selectFrom(request)
                .join(request.requester, requester).fetchJoin()
                .leftJoin(request.decidedBy, decidedBy).fetchJoin()
                .where(
                        statusEq(condition.status()),
                        typeEq(condition.type())
                )
                .orderBy(request.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(request.count())
                .from(request)
                .where(
                        statusEq(condition.status()),
                        typeEq(condition.type())
                )
                .fetchOne();

        return new PageImpl<>(content, pageable, total != null ? total : 0);
    }

    private BooleanExpression statusEq(RequestStatus status) {
        return status != null ? request.status.eq(status) : null;
    }

    private BooleanExpression typeEq(RequestType type) {
        return type != null ? request.type.eq(type) : null;
    }
}