// 하위 작업 상세: 상위 업무 정보, 제목·담당자·완료·내용 수정, 삭제
const URL_SUBTASK = `/tasks/${TASK_ID}/subtasks/${SUBTASK_ID}`;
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

    document.getElementById('title').textContent = subtask.title;
    document.getElementById('done').checked = subtask.done;
    document.getElementById('doneAt').textContent = subtask.done ? fmt(subtask.doneAt) + ' 완료' : '';
    document.getElementById('createdAt').textContent = fmt(subtask.createdAt);
    document.getElementById('content').textContent = subtask.content || '내용이 없습니다.';
    document.getElementById('assigneeLeft').innerHTML = subtask.assignee.left ? ' <span class="left">(나감)</span>' : '';

    // 담당자: 고르면 바로 저장 (처음 한 번만 만든다)
    if (!assigneeSelect) {
        assigneeSelect = memberPicker(document.getElementById('assignee'), t.space.id, subtask.assignee, (picked) => {
            if (picked.id !== subtask.assignee.id) save({ assigneeId: picked.id });
        });
    } else {
        assigneeSelect.set(subtask.assignee);
    }
}

// 저장 후 상세를 다시 불러온다 (진행도·상태가 바뀌었을 수 있어서)
async function save(body) {
    try {
        await api('PATCH', URL_SUBTASK, body);
    } catch (err) {
        showError(err);
    }
    load();
}

document.getElementById('renameButton').addEventListener('click', () => {
    const title = prompt('하위 작업 제목', subtask.title);
    if (title !== null && title.trim() !== '' && title.trim() !== subtask.title) save({ title: title.trim() });
});

document.getElementById('done').addEventListener('change', (e) => save({ done: e.target.checked }));

// 내용 수정: 보기 ↔ 입력칸
function editMode(on) {
    document.getElementById('contentView').classList.toggle('hidden', on);
    document.getElementById('contentEdit').classList.toggle('hidden', !on);
}
document.getElementById('editContent').addEventListener('click', () => {
    document.getElementById('contentInput').value = subtask.content || '';
    editMode(true);
    document.getElementById('contentInput').focus();
});
document.getElementById('cancelContent').addEventListener('click', () => editMode(false));
document.getElementById('saveContent').addEventListener('click', async () => {
    editMode(false);
    await save({ content: document.getElementById('contentInput').value });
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
