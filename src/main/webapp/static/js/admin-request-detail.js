// 요청 상세(API-19), 승인(API-20), 거절(API-21) (REQ-03, REQ-04)
let teams = [];

function teamName(code) {
    const team = teams.find(t => t.code === code);
    return team ? team.name : code;
}

// 대상 히스토리의 변경 내용
function historyText(h) {
    if (!h.field) {
        return '등록·삭제 기록';
    }
    if (h.field === 'CONTENT') {
        return `업무 내용 수정
            <details><summary>펼치기</summary>
                <b>이전</b><pre style="white-space:pre-wrap">${esc(h.beforeValue)}</pre>
                <b>이후</b><pre style="white-space:pre-wrap">${esc(h.afterValue)}</pre>
            </details>`;
    }
    const text = v => h.field === 'STATUS' ? label('status', v)
        : h.field === 'IMPORTANCE' ? label('importance', v)
            : h.field === 'PROGRESS' ? v + '%' : v;
    return `${label('field', h.field)}: ${esc(text(h.beforeValue))} → ${esc(text(h.afterValue))}`;
}

async function load() {
    let r;
    try {
        [r, teams] = await Promise.all([api('GET', '/requests/' + REQUEST_ID), api('GET', '/teams')]);
    } catch (err) {
        showError(err);
        location.href = CTX + '/admin/requests';
        return;
    }

    // 팀 변경은 현재 팀 → 변경할 팀, 히스토리 삭제는 대상 히스토리를 함께 보여 준다 (REQ-03)
    let extra = '';
    if (r.type === 'TEAM_CHANGE') {
        extra = `<tr><th>팀 변경</th><td>${esc(teamName(r.requester.team))} → ${esc(teamName(r.requestedTeam))}</td></tr>`;
    }
    if (r.type === 'HISTORY_DELETE' && r.targetHistory) {
        const h = r.targetHistory;
        extra = `<tr><th>대상 히스토리</th><td>
            업무: <a href="${CTX}/tasks/${h.taskId}">${esc(h.taskTitle)}</a><br>
            ${historyText(h)}<br>
            변경일시: ${fmt(h.createdAt)}</td></tr>`;
    }

    document.getElementById('info').innerHTML = `
        <tr><th>요청자</th><td>${esc(r.requester.name)} (${esc(r.requester.employeeNo)}, ${esc(teamName(r.requester.team))})</td></tr>
        <tr><th>요청타입</th><td>${label('requestType', r.type)}</td></tr>
        <tr><th>요청날짜</th><td>${fmt(r.createdAt)}</td></tr>
        <tr><th>요청이유</th><td>${esc(r.reason)}</td></tr>
        ${extra}
        <tr><th>요청현황</th><td>${label('requestStatus', r.status)}</td></tr>
        <tr><th>최종결정자</th><td>${esc(r.decidedByName)}</td></tr>
        <tr><th>최종결정시간</th><td>${fmt(r.decidedAt)}</td></tr>
        <tr><th>거절 사유</th><td>${esc(r.rejectReason)}</td></tr>`;

    document.getElementById('decision').style.display = r.status === 'PENDING' ? '' : 'none';
}

async function approve() {
    if (!confirm('승인할까요?')) return;
    try {
        await api('POST', `/requests/${REQUEST_ID}/approve`);
        alert('승인했습니다.');
        load();
    } catch (err) {
        showError(err);   // 이미 처리됨(409), 마지막 관리자(409) 등
    }
}

async function reject() {
    const rejectReason = document.getElementById('rejectReason').value;
    try {
        await api('POST', `/requests/${REQUEST_ID}/reject`, { rejectReason });
        alert('거절했습니다.');
        load();
    } catch (err) {
        showError(err);
    }
}

load();