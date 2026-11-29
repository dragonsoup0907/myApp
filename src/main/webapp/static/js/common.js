// API 호출 공통 함수. 실패하면 서버의 에러 응답({ code, message, errors })을 던진다
async function api(method, url, body) {
    const options = { method, headers: {} };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    const res = await fetch(CTX + '/api' + url, options);
    const data = res.status === 204 ? null : await res.json();   // 204(삭제 등)는 본문이 없어서 읽지 않는다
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

// 코드 → 한글 이름
const LABELS = {
    status: { WAITING: '대기중', IN_PROGRESS: '진행중', DONE: '완료' },
    importance: { HIGH: '상', MEDIUM: '중', LOW: '하' },
    field: {
        TITLE: '제목', CONTENT: '업무 내용', IMPORTANCE: '중요도', DUE_DATE: '마감일', STATUS: '진행상태',
        EPIC: '에픽', ASSIGNEE: '담당자',
        SUBTASK_ADD: '하위 작업 추가', SUBTASK_DONE: '하위 작업 완료', SUBTASK_UNDONE: '하위 작업 완료 해제',
        SUBTASK_DELETE: '하위 작업 삭제', SUBTASK_ASSIGNEE: '하위 작업 담당자'
    },
    action: { CREATE: '등록', UPDATE: '수정' },
    target: { TASK: '업무', EPIC: '에픽' }
};

function label(group, code) {
    if (!code) return '';
    return LABELS[group][code] || code;
}

// "2026-11-26T13:20:00" → "2026-11-26 13:20:00"
function fmt(dateTime) {
    return dateTime ? dateTime.replace('T', ' ') : '';
}

// 받침에 맞는 조사. 마지막 글자가 한글이 아니면 "을(를)", "(으)로"처럼 둘 다 적는다
function lastSyllable(word) {
    const text = String(word ?? '');
    const code = text.charCodeAt(text.length - 1) - 0xAC00;
    return (code >= 0 && code <= 11171) ? code % 28 : null;   // 0이면 받침 없음, 8이면 ㄹ 받침
}

function eulReul(word) {
    const batchim = lastSyllable(word);
    if (batchim === null) return '을(를)';
    return batchim === 0 ? '를' : '을';
}

function euRo(word) {
    const batchim = lastSyllable(word);
    if (batchim === null) return '(으)로';
    return (batchim === 0 || batchim === 8) ? '로' : '으로';
}

// 사람 이름. 스페이스에서 나간 사람은 "(나감)"을 붙인다 (HTML로 넣을 때)
function personHtml(person) {
    if (!person) return '';
    return esc(person.name) + (person.left ? ' <span class="left">(나감)</span>' : '');
}

// 진행도 글자: 없으면 "-", 하위 작업이 있으면 "40% (2/5)"
function progressText(progress, subtaskDone, subtaskTotal) {
    if (progress === null || progress === undefined) return '-';
    if (subtaskTotal) return `${progress}% (${subtaskDone}/${subtaskTotal})`;
    return progress + '%';
}

// 코드 값을 화면용 글자로 (DONE → 완료, HIGH → 상)
function valueText(field, value) {
    if (field === 'STATUS') return label('status', value);
    if (field === 'IMPORTANCE') return label('importance', value);
    return value;
}

// 히스토리 한 줄의 변경 내용 (업무 상세, 요약 최근 활동에서 같이 쓴다). 업무 내용은 펼쳐 볼 수 있게
function historyText(h, showContent) {
    if (h.action !== 'UPDATE') {
        return '업무 ' + label('action', h.action);
    }
    switch (h.field) {
        case 'CONTENT':
            if (!showContent) return '업무 내용 수정';
            return `업무 내용 수정
                <details><summary>펼치기</summary>
                    <b>이전</b><pre style="white-space:pre-wrap">${esc(h.beforeValue)}</pre>
                    <b>이후</b><pre style="white-space:pre-wrap">${esc(h.afterValue)}</pre>
                </details>`;
        case 'SUBTASK_ADD':
        case 'SUBTASK_DONE':
        case 'SUBTASK_UNDONE':
            return `${label('field', h.field)}: ${esc(h.afterValue)}`;
        case 'SUBTASK_DELETE':
            return `${label('field', h.field)}: ${esc(h.beforeValue)}`;
        default:
            return `${label('field', h.field)}: ${esc(valueText(h.field, h.beforeValue))} → ${esc(valueText(h.field, h.afterValue))}`;
    }
}

// 날짜 묶음 머리 (요약 최근 활동, 업무 히스토리): "2026-11-28T10:00:00" → 오늘 / 어제 / 11월 25일
function dayLabel(dateTime) {
    const date = new Date(dateTime);
    const today = new Date();
    const yesterday = new Date();
    yesterday.setDate(today.getDate() - 1);
    if (date.toDateString() === today.toDateString()) return '오늘';
    if (date.toDateString() === yesterday.toDateString()) return '어제';
    return `${date.getMonth() + 1}월 ${date.getDate()}일`;
}

// 12분 전, 3시간 전, 하루가 넘으면 11-25 14:20
function relativeTime(dateTime) {
    const minutes = Math.floor((Date.now() - new Date(dateTime).getTime()) / 60000);
    if (minutes < 1) return '방금';
    if (minutes < 60) return minutes + '분 전';
    if (minutes < 60 * 24) return Math.floor(minutes / 60) + '시간 전';
    return dateTime.slice(5, 16).replace('T', ' ');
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

// 글자를 클립보드에 복사. HTTP 접속처럼 클립보드 API를 못 쓰면 입력칸을 선택해서 복사한다
async function copyText(textarea) {
    if (navigator.clipboard && window.isSecureContext) {
        try {
            await navigator.clipboard.writeText(textarea.value);
            return true;
        } catch (e) {
            // 아래 대체 방식으로
        }
    }
    textarea.focus();
    textarea.select();
    try {
        if (document.execCommand('copy')) return true;
    } catch (e) {
        // 실패 안내로
    }
    alert('Ctrl+C로 복사해 주세요.');
    return false;
}

// 스페이스 멤버 목록 (스페이스마다 한 번만 받아 둔다)
const memberCache = {};
function loadSpaceMembers(spaceId) {
    if (!memberCache[spaceId]) {
        memberCache[spaceId] = api('GET', `/spaces/${spaceId}/members`).then(list => {
            // 내 이름에 "(나)"를 붙이려고 내 id도 함께 받아 둔다
            return api('GET', '/members/me').then(me => {
                list.forEach(m => m.isMe = m.memberId === me.id);
                return list;
            });
        });
    }
    return memberCache[spaceId];
}

/**
 * 담당자 선택. 칸을 누르면 스페이스 멤버 목록이 펼쳐지고, 글자를 넣으면 이름·이메일로 걸러진다
 * 사람을 누르면 칸에 이름이 들어가고 onSelect(멤버)를 부른다. 고르지 않고 나가면 원래 담당자로 되돌린다
 * input.dataset.value에 고른 사람의 id가 들어 있다
 */
function memberPicker(input, spaceId, initial, onSelect) {
    const wrap = document.createElement('span');
    wrap.className = 'picker';
    input.parentNode.insertBefore(wrap, input);
    wrap.appendChild(input);
    const list = document.createElement('div');
    list.className = 'picker-list hidden';
    wrap.appendChild(list);

    let selected = initial;     // { id, name }
    let shown = [];
    let active = -1;
    input.autocomplete = 'off';

    function showSelected() {
        input.value = selected ? selected.name : '';
        input.dataset.value = selected ? selected.id : '';
    }

    function choose(member) {
        selected = { id: member.memberId, name: member.name };
        showSelected();
        list.classList.add('hidden');
        if (onSelect) onSelect(selected);
    }

    async function render() {
        const keyword = input.value.trim().toLowerCase();
        const members = await loadSpaceMembers(spaceId);
        shown = members.filter(m => !keyword
            || m.name.toLowerCase().includes(keyword) || m.email.toLowerCase().includes(keyword));
        active = shown.length > 0 ? 0 : -1;
        list.innerHTML = shown.length === 0
            ? '<div class="muted">일치하는 멤버가 없습니다.</div>'
            : shown.map((m, i) => `<div data-i="${i}" class="${i === active ? 'active' : ''}">
                    ${esc(m.name)}${m.isMe ? ' (나)' : ''} <span class="muted">${esc(m.email)}</span></div>`).join('');
        list.classList.remove('hidden');
    }

    // 고르기 전에는 원래 담당자로 되돌린다
    function close() {
        list.classList.add('hidden');
        showSelected();
    }

    input.addEventListener('focus', () => { input.select(); render(); });
    input.addEventListener('input', render);
    // 목록을 누르는 순간 칸에서 포커스가 빠져서(blur) 목록이 먼저 닫히면 선택이 안 된다
    // 그래서 선택은 mousedown(누르는 순간)에 하고, 닫기는 조금 늦춘다
    input.addEventListener('blur', () => setTimeout(close, 150));
    list.addEventListener('mousedown', e => {
        const row = e.target.closest('[data-i]');
        if (row) choose(shown[Number(row.dataset.i)]);
    });
    input.addEventListener('keydown', e => {
        if (e.key === 'Escape') { close(); input.blur(); return; }
        if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault();
            if (shown.length === 0) return;
            active = (active + (e.key === 'ArrowDown' ? 1 : shown.length - 1)) % shown.length;
            list.querySelectorAll('[data-i]').forEach((row, i) => row.classList.toggle('active', i === active));
        }
        if (e.key === 'Enter') {
            e.preventDefault();
            if (active >= 0) { choose(shown[active]); input.blur(); }
        }
    });

    showSelected();
    return {
        get value() { return selected; },
        set(member) { selected = member; showSelected(); }
    };
}

/**
 * 에픽 선택. 칸을 누르면 에픽 선택창이 열린다
 * [검색]은 이름으로 거르고, [등록]은 입력한 이름으로 에픽을 만들어 바로 고른다. 같은 이름이 있으면 그 에픽을 고른다
 * input.dataset.value에 고른 에픽의 id가 들어 있다
 */
function epicPicker(input, spaceId, initial, onSelect) {
    let selected = initial;     // { id, name }
    input.readOnly = true;
    input.classList.add('epic-input');
    input.placeholder = '에픽을 선택하세요';

    const dialog = document.createElement('dialog');
    dialog.innerHTML = `
        <h3 style="margin-top:0">에픽 선택 <button type="button" data-close style="float:right">×</button></h3>
        <div class="toolbar">
            <input data-keyword placeholder="검색어 또는 새 에픽 이름" maxlength="100" size="30">
            <button type="button" data-search>검색</button>
            <button type="button" data-create disabled>등록</button>
        </div>
        <div class="list" data-list></div>`;
    document.body.appendChild(dialog);
    const keywordInput = dialog.querySelector('[data-keyword]');
    const createButton = dialog.querySelector('[data-create]');
    const listBox = dialog.querySelector('[data-list]');
    let epics = [];

    function showSelected() {
        input.value = selected ? selected.name : '';
        input.dataset.value = selected ? selected.id : '';
    }

    function choose(epic) {
        selected = { id: epic.id, name: epic.name };
        showSelected();
        dialog.close();
        if (onSelect) onSelect(selected);
    }

    async function search() {
        const keyword = keywordInput.value.trim();
        try {
            epics = await api('GET', `/spaces/${spaceId}/epics` + (keyword ? '?keyword=' + encodeURIComponent(keyword) : ''));
        } catch (err) {
            showError(err);
            return;
        }
        listBox.innerHTML = epics.length === 0
            ? '<p class="muted">일치하는 에픽이 없습니다. [등록]으로 만들 수 있습니다.</p>'
            : epics.map((e, i) => `<div data-i="${i}"><b>${esc(e.name)}</b>
                    <span class="muted">${esc(e.description)} · 업무 ${e.taskCount}</span></div>`).join('');
    }

    // 입력한 이름으로 에픽 등록 → 바로 선택. 같은 이름이 이미 있으면 그 에픽을 고른다
    async function create() {
        const name = keywordInput.value.trim();
        if (!name) return;
        try {
            choose(await api('POST', `/spaces/${spaceId}/epics`, { name }));
        } catch (err) {
            if (err.code !== 'DUPLICATE_EPIC_NAME') {
                showError(err);
                return;
            }
            const found = await api('GET', `/spaces/${spaceId}/epics?keyword=` + encodeURIComponent(name));
            const same = found.find(e => e.name.toLowerCase() === name.toLowerCase());
            if (same) choose(same);
        }
    }

    input.addEventListener('click', () => {
        keywordInput.value = '';
        createButton.disabled = true;
        dialog.showModal();
        search();
        keywordInput.focus();
    });
    keywordInput.addEventListener('input', () => createButton.disabled = keywordInput.value.trim() === '');
    keywordInput.addEventListener('keydown', e => {
        if (e.key === 'Enter') { e.preventDefault(); search(); }
    });
    dialog.querySelector('[data-search]').addEventListener('click', search);
    createButton.addEventListener('click', create);
    dialog.querySelector('[data-close]').addEventListener('click', () => dialog.close());
    listBox.addEventListener('click', e => {
        const row = e.target.closest('[data-i]');
        if (row) choose(epics[Number(row.dataset.i)]);
    });

    showSelected();
    return {
        get value() { return selected; }
    };
}
