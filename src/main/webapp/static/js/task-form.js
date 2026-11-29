// 업무 등록, 수정. TASK_ID가 null이면 등록 (SPACE_ID 스페이스에)
const form = document.getElementById('taskForm');
let original = null;   // 수정 전 값. 바뀐 항목만 보내기 위해 기억한다
let me = null;
let epicSelect = null;
let assigneeSelect = null;
const subtaskSelects = [];   // 등록 화면의 하위 작업 줄 { titleInput, picker }

// 오늘 날짜 (yyyy-MM-dd, 내 PC 시간 기준)
function today() {
    const d = new Date();
    d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
    return d.toISOString().slice(0, 10);
}

async function init() {
    try {
        me = await api('GET', '/members/me');
    } catch (err) {
        showError(err);
        return;
    }

    // 등록: 에픽은 비어 있고, 담당자는 나
    if (TASK_ID === null) {
        form.elements['dueDate'].min = today();   // 마감일은 오늘 이후만
        document.getElementById('cancelLink').href = `${CTX}/spaces/${SPACE_ID}/tasks`;
        epicSelect = epicPicker(document.getElementById('epic'), SPACE_ID, null);
        assigneeSelect = memberPicker(document.getElementById('assignee'), SPACE_ID, { id: me.id, name: me.name });
        return;
    }

    // 수정: 지금 값을 채운다
    try {
        original = await api('GET', '/tasks/' + TASK_ID);
    } catch (err) {
        showError(err);
        location.href = CTX + '/spaces';
        return;
    }
    SPACE_ID = original.space.id;
    document.getElementById('formTitle').textContent = '업무 수정';
    document.getElementById('editOnly').style.display = '';
    document.getElementById('createOnly').style.display = 'none';
    document.getElementById('cancelLink').href = CTX + '/tasks/' + TASK_ID;
    for (const key of ['title', 'content', 'importance', 'dueDate', 'status']) {
        form.elements[key].value = original[key];
    }
    epicSelect = epicPicker(document.getElementById('epic'), SPACE_ID, original.epic);
    assigneeSelect = memberPicker(document.getElementById('assignee'), SPACE_ID, original.assignee);
    form.elements['dueDate'].addEventListener('change', () => {
        document.getElementById('reasonHint').style.display =
            form.elements['dueDate'].value !== original.dueDate ? '' : 'none';
    });
}

// 등록 화면: 하위 작업 한 줄 추가 (담당자 기본값은 나)
document.getElementById('addSubtaskRow').addEventListener('click', () => {
    const row = document.createElement('p');
    row.innerHTML = `<input class="sub-title" placeholder="하위 작업 제목" maxlength="200" size="30">
        <input class="sub-assignee" size="20"> <button type="button">삭제</button>`;
    document.getElementById('subtaskRows').appendChild(row);
    const item = {
        titleInput: row.querySelector('.sub-title'),
        picker: memberPicker(row.querySelector('.sub-assignee'), SPACE_ID, { id: me.id, name: me.name })
    };
    subtaskSelects.push(item);
    row.querySelector('button').addEventListener('click', () => {
        subtaskSelects.splice(subtaskSelects.indexOf(item), 1);
        row.remove();
    });
    item.titleInput.focus();
});

// PATCH: 바뀐 항목만 보낸다
function changedFields(values) {
    const body = {};
    if (values.title !== original.title) body.title = values.title;
    // textarea는 줄바꿈을 \r\n으로 보내서, 그대로 비교하면 안 바꿔도 바뀐 것으로 보인다
    if (values.content.replace(/\r\n/g, '\n') !== original.content) body.content = values.content;
    if (values.importance !== original.importance) body.importance = values.importance;
    if (values.dueDate !== original.dueDate) body.dueDate = values.dueDate;
    if (values.status !== original.status) body.status = values.status;
    if (epicSelect.value.id !== original.epic.id) body.epicId = epicSelect.value.id;
    if (assigneeSelect.value.id !== original.assignee.id) body.assigneeId = assigneeSelect.value.id;
    return body;
}

form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const values = formToObject(form);
    if (!epicSelect.value) {
        alert('에픽을 선택하세요.');
        return;
    }
    try {
        if (TASK_ID === null) {
            const subtasks = subtaskSelects
                .filter(s => s.titleInput.value.trim() !== '')
                .map(s => ({ title: s.titleInput.value.trim(), assigneeId: s.picker.value.id }));
            const result = await api('POST', `/spaces/${SPACE_ID}/tasks`, {
                title: values.title, content: values.content,
                importance: values.importance, dueDate: values.dueDate,
                epicId: epicSelect.value.id, assigneeId: assigneeSelect.value.id, subtasks
            });
            location.href = CTX + '/tasks/' + result.id;
            return;
        }

        const body = changedFields(values);
        if (Object.keys(body).length === 0) {
            alert('바뀐 항목이 없습니다.');
            return;
        }

        // 미완료 하위 작업이 남았는데 완료로 바꾸면 확인
        const open = original.subtasks.filter(s => !s.done).length;
        if (body.status === 'DONE' && open > 0
            && !confirm(`미완료 하위 작업 ${open}개가 남아 있습니다. 완료할까요?`)) {
            return;
        }
        if (values.reason) body.reason = values.reason;
        body.version = original.version;
        await api('PATCH', '/tasks/' + TASK_ID, body);
        location.href = CTX + '/tasks/' + TASK_ID;
    } catch (err) {
        showError(err);
        // 다른 사람이 먼저 바꿨으면 최신 내용으로 다시 연다
        if (err.code === 'TASK_CONFLICT') location.reload();
    }
});

init();
