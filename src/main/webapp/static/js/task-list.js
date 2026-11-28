// 업무 탭 - 목록 보기: 표, 10개씩 페이지
const TaskList = {
    async load(filters, page) {
        const params = new URLSearchParams({ page });
        for (const key of ['searchType', 'keyword', 'status', 'importance', 'epicId']) {
            if (filters[key]) params.set(key, filters[key]);
        }
        if (filters.mine) params.set('mine', 'true');

        try {
            const data = await api('GET', `/spaces/${SPACE_ID}/tasks?` + params);
            document.getElementById('rows').innerHTML = data.content.length === 0
                ? '<tr><td colspan="8">업무가 없습니다.</td></tr>'
                : data.content.map(t => `
                    <tr>
                        <td>${esc(t.epicName)}</td>
                        <td><a href="${CTX}/tasks/${t.id}">${esc(t.title)}</a></td>
                        <td>${progressText(t.progress, t.subtaskDone, t.subtaskTotal)}</td>
                        <td>${label('status', t.status)}</td>
                        <td>${label('importance', t.importance)}</td>
                        <td>${personHtml(t.assignee)}</td>
                        <td>${fmt(t.updatedAt)}</td>
                        <td class="${t.dDay === 'delay' ? 'delay' : ''}">${t.dDay ?? ''}</td>
                    </tr>`).join('');
            renderPaging(document.getElementById('paging'), data, (p) => Space.changePage(p));
        } catch (err) {
            showError(err);
        }
    }
};
