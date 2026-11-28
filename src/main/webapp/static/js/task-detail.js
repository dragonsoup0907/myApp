// 업무 상세: 담당자 바로 변경, 하위 작업(체크·제목·담당자·삭제·추가), 히스토리, 삭제
let task = null;
let me = null;
let newSubtaskAssignee = null;

async function loadDetail() {
    try {
        [me, task] = await Promise.all([api('GET', '/members/me'), api('GET', '/tasks/' + TASK_ID)]);
    } catch (err) {
        showError(err);
        location.href = CTX + '/spaces';
        return;
    }
    document.getElementById('backLink').href = `${CTX}/spaces/${task.space.id}/tasks`;
    newSubtaskAssignee = memberPicker(document.getElementById('newSubtaskAssignee'), task.space.id,
        { id: me.id, name: me.name });
    render(task);
}

// 상세 응답으로 화면 전체를 다시 그린다 (하위 작업 API도 상세를 돌려준다)
function render(detail) {
    task = detail;
    document.getElementById('info').innerHTML = `
        <tr><th>스페이스</th><td>${esc(task.space.name)}</td></tr>
        <tr><th>에픽</th><td>${esc(task.epic.name)}</td></tr>
        <tr><th>제목</th><td>${esc(task.title)}</td></tr>
        <tr><th>작성자</th><td>${personHtml(task.writer)}</td></tr>
        <tr><th>담당자</th><td><input id="assignee" size="20">${task.assignee.left ? ' <span class="left">(나감)</span>' : ''}</td></tr>
        <tr><th>진행도</th><td>${progressText(task.progress, task.subtasks.filter(s => s.done).length, task.subtasks.length)}</td></tr>
        <tr><th>진행상태</th><td>${label('status', task.status)}</td></tr>
        <tr><th>중요도</th><td>${label('importance', task.importance)}</td></tr>
        <tr><th>마감일</th><td>${task.dueDate}
            <span class="${task.dDay === 'delay' ? 'delay' : ''}">${task.dDay ?? ''}</span></td></tr>
        <tr><th>최근 수정일</th><td>${fmt(task.updatedAt)}</td></tr>
        <tr><th>업무 내용</th><td><pre style="white-space:pre-wrap;margin:0">${esc(task.content)}</pre></td></tr>`;

    // 담당자: 고르면 바로 저장
    memberPicker(document.getElementById('assignee'), task.space.id, task.assignee, (picked) => {
        if (picked.id !== task.assignee.id) save('PATCH', '/tasks/' + TASK_ID, { assigneeId: picked.id, version: task.version });
    });

    // 하위 작업
    const done = task.subtasks.filter(s => s.done).length;
    document.getElementById('subtaskSummary').textContent =
        task.subtasks.length === 0 ? '' : `${done}/${task.subtasks.length} (${Math.round(done / task.subtasks.length * 100)}%)`;
    const rows = document.getElementById('subtasks');
    rows.innerHTML = task.subtasks.length === 0
        ? '<tr><td colspan="4">하위 작업이 없습니다.</td></tr>'
        : task.subtasks.map((s, i) => `
            <tr>
                <td><input type="checkbox" data-check="${i}" ${s.done ? 'checked' : ''}></td>
                <td><a href="#" data-rename="${i}" title="눌러서 제목 수정">${esc(s.title)}</a></td>
                <td><input data-assignee="${i}" size="16">${s.assignee.left ? ' <span class="left">(나감)</span>' : ''}</td>
                <td><button type="button" data-delete="${i}">삭제</button></td>
            </tr>`).join('');
    rows.querySelectorAll('[data-assignee]').forEach(input => {
        const s = task.subtasks[Number(input.dataset.assignee)];
        memberPicker(input, task.space.id, s.assignee, (picked) => {
            if (picked.id !== s.assignee.id) save('PATCH', subtaskUrl(s), { assigneeId: picked.id });
        });
    });

    // 히스토리: 최신순
    document.getElementById('histories').innerHTML = task.histories.length === 0
        ? '<tr><td colspan="4">히스토리가 없습니다.</td></tr>'
        : task.histories.map(h => `
            <tr>
                <td>${fmt(h.createdAt)}</td>
                <td>${esc(h.actorName)}</td>
                <td>${historyText(h, true)}</td>
                <td>${esc(h.reason)}</td>
            </tr>`).join('');
}

function subtaskUrl(subtask) {
    return `/tasks/${TASK_ID}/subtasks/${subtask.id}`;
}

// 저장 후 돌아온 상세로 다시 그린다. 다른 사람이 먼저 바꿨으면 최신 내용을 다시 불러온다
async function save(method, url, body) {
    try {
        render(await api(method, url, body));
    } catch (err) {
        showError(err);
        render(await api('GET', '/tasks/' + TASK_ID));
    }
}

// 하위 작업 체크·제목 수정·삭제
document.getElementById('subtasks').addEventListener('click', (e) => {
    const t = e.target;
    if (t.dataset.rename) {
        e.preventDefault();
        const s = task.subtasks[Number(t.dataset.rename)];
        const title = prompt('하위 작업 제목', s.title);
        if (title !== null && title.trim() !== '' && title.trim() !== s.title) {
            save('PATCH', subtaskUrl(s), { title: title.trim() });
        }
    }
    if (t.dataset.delete) {
        const s = task.subtasks[Number(t.dataset.delete)];
        if (confirm(`하위 작업 [${s.title}]을 삭제할까요?`)) save('DELETE', subtaskUrl(s));
    }
});
document.getElementById('subtasks').addEventListener('change', (e) => {
    if (e.target.dataset.check === undefined) return;
    const s = task.subtasks[Number(e.target.dataset.check)];
    save('PATCH', subtaskUrl(s), { done: e.target.checked });
});

// 하위 작업 추가 (담당자 기본값은 나)
async function addSubtask() {
    const input = document.getElementById('newSubtaskTitle');
    const title = input.value.trim();
    if (!title) return;
    await save('POST', `/tasks/${TASK_ID}/subtasks`, { title, assigneeId: newSubtaskAssignee.value.id });
    input.value = '';
    input.focus();
}
document.getElementById('addSubtask').addEventListener('click', addSubtask);
document.getElementById('newSubtaskTitle').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') addSubtask();
});

// 업무 삭제: 히스토리·하위 작업까지 영구 삭제되므로 건수를 보여 주고 확인
async function deleteTask() {
    const message = `이 업무를 삭제하면 업무 내용, 업무 히스토리 ${task.historyCount}건, `
        + `하위 작업 ${task.subtasks.length}건이 모두 삭제되며 되돌릴 수 없습니다. 삭제할까요?`;
    if (!confirm(message)) return;
    try {
        await api('DELETE', '/tasks/' + TASK_ID);
        alert('삭제되었습니다.');
        location.href = `${CTX}/spaces/${task.space.id}/tasks`;
    } catch (err) {
        showError(err);
    }
}

loadDetail();
