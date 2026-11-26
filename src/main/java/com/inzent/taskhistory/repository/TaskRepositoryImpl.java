package com.inzent.taskhistory.repository;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;
import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.TaskSearchCondition;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static com.inzent.taskhistory.domain.QMember.member;
import static com.inzent.taskhistory.domain.QTask.task;

// TaskRepository의 QueryDSL 구현. 이름이 TaskRepository + Impl이면 Spring Data가 자동으로 연결한다 (I-35)
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    // 업무 목록: 삭제 제외, 팀 필터, 검색·필터, 수정일 내림차순 (TSK-01, I-11)
    @Override
    public Page<Task> search(TaskSearchCondition condition, Team team, Pageable pageable) {
        List<Task> content = queryFactory
                .selectFrom(task)
                .join(task.writer, member).fetchJoin()   // 작성자를 함께 가져온다 (N+1 방지)
                .where(
                        task.deletedAt.isNull(),
                        teamEq(team),
                        keywordContains(condition.searchType(), condition.keyword()),
                        statusEq(condition.status()),
                        importanceEq(condition.importance())
                )
                .orderBy(task.updatedAt.desc())          // 수정일 내림차순 (정렬은 여기서 고정)
                .offset(pageable.getOffset())            // 건너뛸 개수
                .limit(pageable.getPageSize())           // 가져올 개수
                .fetch();

        Long total = queryFactory
                .select(task.count())
                .from(task)
                .join(task.writer, member)
                .where(
                        task.deletedAt.isNull(),
                        teamEq(team),
                        keywordContains(condition.searchType(), condition.keyword()),
                        statusEq(condition.status()),
                        importanceEq(condition.importance())
                )
                .fetchOne();

        return new PageImpl<>(content, pageable, total != null ? total : 0);
    }

    // 조건 메서드가 null을 돌려주면 QueryDSL이 where에서 그 조건을 뺀다
    private BooleanExpression teamEq(Team team) {
        return team != null ? task.team.eq(team) : null;   // 관리자는 team = null → 전체
    }

    private BooleanExpression keywordContains(String searchType, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        if ("WRITER".equals(searchType)) {
            return member.name.contains(keyword);
        }
        return task.title.contains(keyword);
    }

    private BooleanExpression statusEq(TaskStatus status) {
        return status != null ? task.status.eq(status) : null;
    }

    private BooleanExpression importanceEq(Importance importance) {
        return importance != null ? task.importance.eq(importance) : null;
    }
}