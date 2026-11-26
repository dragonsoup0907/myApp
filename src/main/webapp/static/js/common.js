// API 호출 공통 함수. 실패하면 서버의 에러 응답({ code, message, errors })을 던진다
async function api(method, url, body) {
    const options = { method, headers: {} };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    const res = await fetch(CTX + '/api' + url, options);
    const data = res.status === 204 ? null : await res.json();
    if (!res.ok) {
        // 로그인이 필요하면 로그인 화면으로
        if (data && data.code === 'UNAUTHENTICATED') {
            location.href = CTX + '/login';
        }
        throw data || { message: '요청에 실패했습니다.' };
    }
    return data;
}

// 에러 메시지 표시. 입력값 오류면 항목별 이유도 함께 보여 준다
function showError(err) {
    let msg = err.message || '오류가 발생했습니다.';
    if (err.errors) {
        msg += '\n' + err.errors.map(e => '- ' + e.field + ': ' + e.reason).join('\n');
    }
    alert(msg);
}

// 폼 입력값을 객체로 바꾼다 ({ name: value })
function formToObject(form) {
    return Object.fromEntries(new FormData(form));
}

// 화면에 넣을 글자의 HTML 특수문자를 바꾼다 (사용자 입력이 태그로 실행되지 않게)
function esc(value) {
    if (value === null || value === undefined) return '';
    return String(value).replace(/[&<>"']/g, c =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// 코드 → 한글 이름 (API 공통 시트)
const LABELS = {
    status: { WAITING: '대기중', IN_PROGRESS: '진행중', DONE: '완료', ON_HOLD: '보류', CANCELED: '취소' },
    importance: { HIGH: '상', MEDIUM: '중', LOW: '하' },
    requestType: { ROLE_GRANT: '관리자 권한 부여', ROLE_REVOKE: '관리자 권한 해제', TEAM_CHANGE: '팀 변경', HISTORY_DELETE: '히스토리 삭제' },
    requestStatus: { PENDING: '대기', APPROVED: '승인', REJECTED: '거절' },
    field: { TITLE: '제목', CONTENT: '업무 내용', IMPORTANCE: '중요도', DUE_DATE: '마감일', PROGRESS: '진행도', STATUS: '진행상태' },
    action: { CREATE: '등록', UPDATE: '수정', DELETE: '삭제' }
};

function label(group, code) {
    if (!code) return '';
    return LABELS[group][code] || code;
}

// "2026-11-26T13:20:00" → "2026-11-26 13:20:00"
function fmt(dateTime) {
    return dateTime ? dateTime.replace('T', ' ') : '';
}

// 페이지 번호 버튼
function renderPaging(element, pageData, onClick) {
    // 요청한 페이지가 마지막 페이지를 넘으면(그 사이 데이터가 줄어든 경우 등) 마지막 페이지를 다시 불러온다
    if (pageData.totalPages > 0 && pageData.page > pageData.totalPages) {
        onClick(pageData.totalPages);
        return;
    }

    element.innerHTML = '';
    for (let p = 1; p <= pageData.totalPages; p++) {
        const button = document.createElement('button');
        button.textContent = p;
        button.disabled = p === pageData.page;
        button.onclick = () => onClick(p);
        element.appendChild(button);
    }
}

async function logout() {
    try {
        await api('POST', '/auth/logout');
    } finally {
        location.href = CTX + '/login';
    }
}