// 업무 상세 (API-12, TSK-03)
async function loadDetail() {
    let me, task;
    try {
        [me, task] = await Promise.all([api('GET', '/members/me'), api('GET', '/tasks/' + TASK_ID)]);
    } catch (err) {
        showError(err);
        location.href = CTX + '/tasks';
        return;
    }

    document.getElementById('info').innerHTML = `
        <tr><th>제목</th><td>${esc(task.title)}</td></tr>
        <tr><th>작성자</th><td>${esc(task.writer.name)}</td></tr>
        <tr><th>진행도</th><td>${task.progress}%</td></tr>
        <tr><th>진행상태</th><td>${label('status', task.status)}</td></tr>
        <tr><th>중요도</th><td>${label('importance', task.importance)}</td></tr>
        <tr><th>마감일</th><td>${task.dueDate}
            <span class="${task.dDay === 'delay' ? 'delay' : ''}">${task.dDay ?? ''}</span></td></tr>
        <tr><th>최근 수정일</th><td>${fmt(task.updatedAt)}</td></tr>
        <tr><th>업무 내용</th><td><pre style="white-space:pre-wrap;margin:0">${esc(task.content)}</pre></td></tr>`;

    // 권한 없는 버튼은 보이지 않는다: 수정은 작성자·관리자, 삭제는 관리자 또는 대기중인 업무의 작성자
    const isWriter = task.writer.id === me.id;
    if (isWriter || me.isAdmin) {
        document.getElementById('editButton').style.display = '';
    }
    if (me.isAdmin || (isWriter && task.status === 'WAITING')) {
        document.getElementById('deleteButton').style.display = '';
    }

    // 히스토리: 최신순. 삭제 요청 버튼은 작성자에게만 (TSK-07)
    document.getElementById('histories').innerHTML = task.histories.length === 0
        ? '<tr><td colspan="5">히스토리가 없습니다.</td></tr>'
        : task.histories.map(h => `
            <tr>
                <td>${fmt(h.createdAt)}</td>
                <td>${esc(h.actorName)}</td>
                <td>${historyText(h)}</td>
                <td>${esc(h.reason)}</td>
                <td>${isWriter ? `<button type="button" onclick="requestHistoryDelete(${h.id})">삭제 요청</button>` : ''}</td>
            </tr>`).join('');
}

// 히스토리 한 줄의 변경 내용. 업무 내용 변경은 접어 두고 펼치면 이전·이후 내용을 보여 준다 (TSK-03)
function historyText(h) {
    if (h.action !== 'UPDATE') {
        return '업무 ' + label('action', h.action);
    }
    if (h.field === 'CONTENT') {
        return `업무 내용 수정
            <details><summary>펼치기</summary>
                <b>이전</b><pre style="white-space:pre-wrap">${esc(h.beforeValue)}</pre>
                <b>이후</b><pre style="white-space:pre-wrap">${esc(h.afterValue)}</pre>
            </details>`;
    }
    return `${label('field', h.field)}: ${esc(valueText(h.field, h.beforeValue))} → ${esc(valueText(h.field, h.afterValue))}`;
}

// 코드 값을 화면용 글자로 (DONE → 완료, 80 → 80%)
function valueText(field, value) {
    if (field === 'STATUS') return label('status', value);
    if (field === 'IMPORTANCE') return label('importance', value);
    if (field === 'PROGRESS') return value + '%';
    return value;
}

async function deleteTask() {
    if (!confirm('업무를 삭제할까요?')) return;
    try {
        await api('DELETE', '/tasks/' + TASK_ID);
        alert('삭제되었습니다.');
        location.href = CTX + '/tasks';
    } catch (err) {
        showError(err);
    }
}

async function requestHistoryDelete(historyId) {
    const reason = prompt('삭제 요청 사유를 입력하세요.');
    if (reason === null) return;   // 취소
    try {
        await api('POST', `/tasks/${TASK_ID}/histories/${historyId}/delete-requests`, { reason });
        alert('삭제 요청을 보냈습니다. 관리자가 승인하면 숨겨집니다.');
    } catch (err) {
        showError(err);
    }
}

loadDetail();