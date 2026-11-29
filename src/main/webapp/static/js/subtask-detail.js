// 하위 작업 상세: 상위 업무 정보, 보기 ↔ 수정(제목·담당자·완료·내용을 한 번에), 삭제
const URL_SUBTASK = `/tasks/${TASK_ID}/subtasks/${SUBTASK_ID}`;
const form = document.getElementById('editForm');
let subtask = null;
let assigneeSelect = null;

async function load() {
    try {
        subtask = await api('GET', URL_SUBTASK);
    } catch (err) {
        showError(err);
        location.href = CTX + '/tasks/' + TASK_ID;
        return;
    }
    render();
}

function render() {
    const t = subtask.task;
    document.getElementById('parent').innerHTML = `
        <tr><th>업무</th><td><a href="${CTX}/tasks/${t.id}">${esc(t.title)}</a></td></tr>
        <tr><th>스페이스</th><td><a href="${CTX}/spaces/${t.space.id}/tasks">${esc(t.space.name)}</a></td></tr>
        <tr><th>에픽</th><td>${esc(t.epic.name)}</td></tr>
        <tr><th>담당자</th><td>${personHtml(t.assignee)}</td></tr>
        <tr><th>진행상태</th><td>${label('status', t.status)} · ${progressText(t.progress)}</td></tr>`;

    document.getElementById('info').innerHTML = `
        <tr><th>제목</th><td>${esc(subtask.title)}</td></tr>
        <tr><th>담당자</th><td>${personHtml(subtask.assignee)}</td></tr>
        <tr><th>완료</th><td>${subtask.done ? '완료 <span class="muted">' + fmt(subtask.doneAt) + '</span>' : '미완료'}</td></tr>
        <tr><th>등록일</th><td>${fmt(subtask.createdAt)}</td></tr>
        <tr><th>내용</th><td><pre style="white-space:pre-wrap;margin:0">${esc(subtask.content) || '<span class="muted">내용이 없습니다.</span>'}</pre></td></tr>`;
}

// 보기 ↔ 수정
function editMode(on) {
    document.getElementById('viewMode').classList.toggle('hidden', on);
    form.classList.toggle('hidden', !on);
}

document.getElementById('editButton').addEventListener('click', () => {
    form.elements['title'].value = subtask.title;
    form.elements['done'].checked = subtask.done;
    form.elements['content'].value = subtask.content || '';
    if (!assigneeSelect) {
        assigneeSelect = memberPicker(document.getElementById('assignee'), subtask.task.space.id, subtask.assignee);
    } else {
        assigneeSelect.set(subtask.assignee);
    }
    editMode(true);
    form.elements['title'].focus();
});

document.getElementById('cancelButton').addEventListener('click', () => editMode(false));

// 저장: 바뀐 항목만 한 번에 보낸다
form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const body = {};
    const title = form.elements['title'].value.trim();
    const content = form.elements['content'].value.replace(/\r\n/g, '\n');   // textarea 줄바꿈(\r\n)을 저장된 값(\n)과 맞춰 비교
    if (title !== subtask.title) body.title = title;
    if (assigneeSelect.value.id !== subtask.assignee.id) body.assigneeId = assigneeSelect.value.id;
    if (form.elements['done'].checked !== subtask.done) body.done = form.elements['done'].checked;
    if (content !== (subtask.content || '')) body.content = content;
    if (Object.keys(body).length === 0) {
        editMode(false);
        return;
    }
    try {
        await api('PATCH', URL_SUBTASK, body);
        editMode(false);
        load();   // 진행도·상태가 바뀌었을 수 있어서 다시 불러온다
    } catch (err) {
        showError(err);
    }
});

document.getElementById('deleteButton').addEventListener('click', async () => {
    if (!confirm(`하위 작업 [${subtask.title}]을 삭제할까요?`)) return;
    try {
        await api('DELETE', URL_SUBTASK);
        location.href = CTX + '/tasks/' + TASK_ID;
    } catch (err) {
        showError(err);
    }
});

load();
