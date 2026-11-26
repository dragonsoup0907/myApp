// 업무 등록(API-13), 수정(API-14). TASK_ID가 null이면 등록
const form = document.getElementById('taskForm');
let original = null;   // 수정 전 값. 바뀐 항목만 보내기 위해 기억한다

// 오늘 날짜 (yyyy-MM-dd, 내 PC 시간 기준)
function today() {
    const d = new Date();
    d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
    return d.toISOString().slice(0, 10);
}

async function init() {
    if (TASK_ID === null) {
        form.elements['dueDate'].min = today();   // 마감일은 오늘 이후만 (TSK-04)
        return;
    }

    document.getElementById('formTitle').textContent = '업무 수정';
    document.getElementById('editOnly').style.display = '';
    document.getElementById('cancelLink').href = CTX + '/tasks/' + TASK_ID;

    try {
        original = await api('GET', '/tasks/' + TASK_ID);
    } catch (err) {
        showError(err);
        location.href = CTX + '/tasks';
        return;
    }
    for (const key of ['title', 'content', 'importance', 'dueDate', 'progress', 'status']) {
        form.elements[key].value = original[key];
    }
    form.elements['progress'].addEventListener('input', updateReasonHint);
    form.elements['dueDate'].addEventListener('change', updateReasonHint);
}

// 사유가 필요한 경우 안내를 보여 준다 (D-08)
function updateReasonHint() {
    const progressLowered = Number(form.elements['progress'].value) < original.progress;
    const dueDateChanged = form.elements['dueDate'].value !== original.dueDate;
    document.getElementById('reasonHint').style.display = (progressLowered || dueDateChanged) ? '' : 'none';
}

// PATCH: 바뀐 항목만 보낸다 (D-16)
function changedFields(values) {
    const body = {};
    if (values.title !== original.title) body.title = values.title;
    if (values.content.replace(/\r\n/g, '\n') !== original.content) body.content = values.content;
    if (values.importance !== original.importance) body.importance = values.importance;
    if (values.dueDate !== original.dueDate) body.dueDate = values.dueDate;
    if (Number(values.progress) !== original.progress) body.progress = Number(values.progress);
    if (values.status !== original.status) body.status = values.status;
    return body;
}

form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const values = formToObject(form);
    try {
        if (TASK_ID === null) {
            const result = await api('POST', '/tasks', {
                title: values.title, content: values.content,
                importance: values.importance, dueDate: values.dueDate
            });
            location.href = CTX + '/tasks/' + result.id;
            return;
        }

        const body = changedFields(values);
        if (Object.keys(body).length === 0) {
            alert('바뀐 항목이 없습니다.');
            return;
        }
        if (values.reason) body.reason = values.reason;
        await api('PATCH', '/tasks/' + TASK_ID, body);
        location.href = CTX + '/tasks/' + TASK_ID;
    } catch (err) {
        showError(err);
    }
});

init();