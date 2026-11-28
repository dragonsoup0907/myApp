// 내 업무: 모든 스페이스, 완료는 체크하면 보여 준다
async function loadMyTasks(page) {
    const includeDone = document.getElementById('includeDone').checked;
    try {
        const data = await api('GET', `/tasks/mine?page=${page}&includeDone=${includeDone}`);
        document.getElementById('rows').innerHTML = data.content.length === 0
            ? '<tr><td colspan="8">업무가 없습니다.</td></tr>'
            : data.content.map(t => `
                <tr>
                    <td><a href="${CTX}/spaces/${t.spaceId}/tasks">${esc(t.spaceName)}</a></td>
                    <td>${esc(t.epicName)}</td>
                    <td><a href="${CTX}/tasks/${t.id}">${esc(t.title)}</a>
                        ${t.subtaskOnly ? '<span class="badge">하위 작업 담당</span>' : ''}</td>
                    <td>${progressText(t.progress)}</td>
                    <td>${label('status', t.status)}</td>
                    <td>${label('importance', t.importance)}</td>
                    <td>${t.dueDate}</td>
                    <td class="${t.dDay === 'delay' ? 'delay' : ''}">${t.dDay ?? ''}</td>
                </tr>`).join('');
        renderPaging(document.getElementById('paging'), data, loadMyTasks);
    } catch (err) {
        showError(err);
    }
}

document.getElementById('includeDone').addEventListener('change', () => loadMyTasks(1));
loadMyTasks(1);
