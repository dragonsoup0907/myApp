// 업무 목록 조회 (API-11, TSK-01, TSK-02)
async function loadTasks(page) {
    const form = document.getElementById('searchForm');
    const params = new URLSearchParams({ page });
    for (const [key, value] of Object.entries(formToObject(form))) {
        if (value) params.append(key, value);   // 빈 조건은 보내지 않는다
    }

    try {
        const data = await api('GET', '/tasks?' + params);
        document.getElementById('rows').innerHTML = data.content.length === 0
            ? '<tr><td colspan="7">업무가 없습니다.</td></tr>'
            : data.content.map(t => `
                <tr>
                    <td><a href="${CTX}/tasks/${t.id}">${esc(t.title)}</a></td>
                    <td>${t.progress}%</td>
                    <td>${label('status', t.status)}</td>
                    <td>${label('importance', t.importance)}</td>
                    <td>${esc(t.writerName)}</td>
                    <td>${fmt(t.updatedAt)}</td>
                    <td class="${t.dDay === 'delay' ? 'delay' : ''}">${t.dDay ?? ''}</td>
                </tr>`).join('');
        renderPaging(document.getElementById('paging'), data, loadTasks);
    } catch (err) {
        showError(err);
    }
}

document.getElementById('searchForm').addEventListener('submit', (e) => {
    e.preventDefault();
    loadTasks(1);
});

loadTasks(1);