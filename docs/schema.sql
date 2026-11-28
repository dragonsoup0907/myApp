-- taskhistory DB 스키마 (스페이스 · 에픽 · 업무 · 하위 작업)
-- 기준: docs/requirements.md
-- 기존 테이블을 모두 지운 뒤 빈 DB에 이 순서대로 실행한다 (FK 때문에 순서가 중요하다).
-- hbm2ddl.auto=validate 이므로 엔티티와 이 DDL이 맞아야 서버가 시작된다.

-- 회원
CREATE TABLE `members` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '회원 번호',
  `pwd` varchar(255) NOT NULL COMMENT '비밀번호 (bcrypt 해시)',
  `name` varchar(50) NOT NULL COMMENT '이름',
  `email` varchar(255) NOT NULL COMMENT '이메일 (로그인 아이디, 소문자로 저장)',
  `login_fail_count` tinyint NOT NULL DEFAULT '0' COMMENT '로그인 연속 실패 횟수',
  `locked_at` datetime DEFAULT NULL COMMENT '계정 잠금 시각 (15분이 지나면 자동 해제로 판단)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '가입일',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_members_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='회원정보';

-- 스페이스
CREATE TABLE `spaces` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '스페이스 번호',
  `name` varchar(100) NOT NULL COMMENT '스페이스 이름',
  `owner_id` bigint NOT NULL COMMENT '주인 (만든 사람, 넘길 수 있음)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '만든 날',
  PRIMARY KEY (`id`),
  KEY `fk_spaces_owner` (`owner_id`),
  CONSTRAINT `fk_spaces_owner` FOREIGN KEY (`owner_id`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='스페이스';

-- 스페이스 멤버 (주인도 한 행으로 들어간다)
CREATE TABLE `space_members` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '번호',
  `space_id` bigint NOT NULL COMMENT '스페이스',
  `member_id` bigint NOT NULL COMMENT '회원',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '들어온 날',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_space_members` (`space_id`,`member_id`),
  KEY `fk_space_members_member` (`member_id`),
  CONSTRAINT `fk_space_members_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`),
  CONSTRAINT `fk_space_members_member` FOREIGN KEY (`member_id`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='스페이스 멤버';

-- 에픽 (업무를 묶는 주제. 담당자 없음)
CREATE TABLE `epics` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '에픽 번호',
  `space_id` bigint NOT NULL COMMENT '스페이스',
  `name` varchar(100) NOT NULL COMMENT '에픽 이름 (스페이스 안에서 중복 불가)',
  `description` varchar(1000) DEFAULT NULL COMMENT '설명',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '만든 날',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_epics_space_name` (`space_id`,`name`),
  CONSTRAINT `fk_epics_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='에픽';

-- 업무
CREATE TABLE `tasks` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '업무 번호',
  `space_id` bigint NOT NULL COMMENT '스페이스 (등록 시 정하고 바꾸지 않음)',
  `epic_id` bigint NOT NULL COMMENT '에픽',
  `writer_id` bigint NOT NULL COMMENT '작성자 (바뀌지 않음)',
  `assignee_id` bigint NOT NULL COMMENT '담당자',
  `title` varchar(200) NOT NULL COMMENT '제목',
  `content` text NOT NULL COMMENT '업무 내용',
  `importance` enum('HIGH','MEDIUM','LOW') NOT NULL COMMENT '중요도',
  `status` enum('WAITING','IN_PROGRESS','DONE') NOT NULL DEFAULT 'WAITING' COMMENT '진행상태',
  `progress` tinyint DEFAULT NULL COMMENT '진행도 (0~100, 하위 작업이 없고 완료가 아니면 NULL)',
  `due_date` date NOT NULL COMMENT '마감일',
  `version` int NOT NULL DEFAULT '0' COMMENT '동시 수정 확인용 버전',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일 (목록 정렬 기준)',
  PRIMARY KEY (`id`),
  KEY `idx_tasks_space_updated_at` (`space_id`,`updated_at`),
  KEY `fk_tasks_epic` (`epic_id`),
  KEY `fk_tasks_writer` (`writer_id`),
  KEY `fk_tasks_assignee` (`assignee_id`),
  CONSTRAINT `fk_tasks_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`),
  CONSTRAINT `fk_tasks_epic` FOREIGN KEY (`epic_id`) REFERENCES `epics` (`id`),
  CONSTRAINT `fk_tasks_writer` FOREIGN KEY (`writer_id`) REFERENCES `members` (`id`),
  CONSTRAINT `fk_tasks_assignee` FOREIGN KEY (`assignee_id`) REFERENCES `members` (`id`),
  CONSTRAINT `chk_tasks_progress` CHECK ((`progress` between 0 and 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='업무';

-- 하위 작업
CREATE TABLE `subtasks` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '하위 작업 번호',
  `task_id` bigint NOT NULL COMMENT '업무',
  `assignee_id` bigint NOT NULL COMMENT '담당자',
  `title` varchar(200) NOT NULL COMMENT '제목',
  `content` text COMMENT '내용 (선택)',
  `is_done` enum('Y','N') NOT NULL DEFAULT 'N' COMMENT '완료 여부',
  `done_at` datetime DEFAULT NULL COMMENT '마지막으로 완료한 시각 (완료를 풀면 NULL, 주간보고에서 사용)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일',
  PRIMARY KEY (`id`),
  KEY `idx_subtasks_task_id` (`task_id`),
  KEY `fk_subtasks_assignee` (`assignee_id`),
  CONSTRAINT `fk_subtasks_task` FOREIGN KEY (`task_id`) REFERENCES `tasks` (`id`),
  CONSTRAINT `fk_subtasks_assignee` FOREIGN KEY (`assignee_id`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='하위 작업';

-- 업무 히스토리 (수정하지 않는다. 업무를 지우면 함께 지운다)
CREATE TABLE `task_histories` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '히스토리 번호',
  `task_id` bigint NOT NULL COMMENT '업무 번호',
  `actor_id` bigint NOT NULL COMMENT '변경자',
  `action` enum('CREATE','UPDATE') NOT NULL COMMENT '동작 (등록/수정)',
  `field` enum('TITLE','CONTENT','IMPORTANCE','DUE_DATE','PROGRESS','STATUS',
               'EPIC','ASSIGNEE','SUBTASK_ADD','SUBTASK_DONE','SUBTASK_UNDONE','SUBTASK_DELETE','SUBTASK_ASSIGNEE')
           DEFAULT NULL COMMENT '변경 항목 (UPDATE일 때만)',
  `before_value` text COMMENT '이전 값',
  `after_value` text COMMENT '이후 값',
  `reason` varchar(500) DEFAULT NULL COMMENT '변경 사유 (마감일 변경 시 필수)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '변경일시',
  PRIMARY KEY (`id`),
  KEY `idx_task_histories_task_id` (`task_id`),
  KEY `idx_task_histories_created_at` (`created_at`),
  KEY `fk_task_histories_actor` (`actor_id`),
  CONSTRAINT `fk_task_histories_actor` FOREIGN KEY (`actor_id`) REFERENCES `members` (`id`),
  CONSTRAINT `fk_task_histories_task` FOREIGN KEY (`task_id`) REFERENCES `tasks` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='업무 히스토리';

-- 삭제 기록 (업무·에픽을 지운 사람과 시각. 지운 대상과는 FK로 묶지 않는다)
CREATE TABLE `deletion_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '삭제 기록 번호',
  `space_id` bigint NOT NULL COMMENT '스페이스',
  `target_type` enum('TASK','EPIC') NOT NULL COMMENT '지운 대상 종류',
  `title` varchar(200) NOT NULL COMMENT '지운 업무 제목 또는 에픽 이름',
  `epic_name` varchar(100) DEFAULT NULL COMMENT '업무가 속했던 에픽 (업무일 때만)',
  `deleted_by` bigint NOT NULL COMMENT '지운 사람',
  `deleted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '지운 시각',
  PRIMARY KEY (`id`),
  KEY `idx_deletion_logs_space_deleted_at` (`space_id`,`deleted_at`),
  KEY `fk_deletion_logs_deleted_by` (`deleted_by`),
  CONSTRAINT `fk_deletion_logs_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`),
  CONSTRAINT `fk_deletion_logs_deleted_by` FOREIGN KEY (`deleted_by`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='업무·에픽 삭제 기록';
