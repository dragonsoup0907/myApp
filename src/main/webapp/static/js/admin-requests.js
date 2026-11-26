// 요청 목록 (API-18, REQ-02)
async function loadRequests(page) {
    const params = new URLSearchParams({ page });
    for (const [key, value] of Object.entries(formToObject(document.getElementById('filterForm')))) {
        if (value) params.append(key, value);
    }

    try {
        const data = await api('GET', '/requests?' + params);
        document.getElementById('rows').innerHTML = data.content.length === 0
            ? '<tr><td colspan="7">요청이 없습니다.</td></tr>'
            : data.content.map(r => `
                <tr>
                    <td><a href="${CTX}/admin/requests/${r.id}">${r.id}</a></td>
                    <td>${esc(r.requesterName)} (${esc(r.requesterEmployeeNo)})</td>
                    <td>${label('requestType', r.type)}</td>
                    <td>${label('requestStatus', r.status)}</td>
                    <td>${fmt(r.createdAt)}</td>
                    <td>${esc(r.decidedByName)}</td>
                    <td>${fmt(r.decidedAt)}</td>
                </tr>`).join('');
        renderPaging(document.getElementById('paging'), data, loadRequests);
    } catch (err) {
        showError(err);
    }
}

document.getElementById('filterForm').addEventListener('submit', (e) => {
    e.preventDefault();
    loadRequests(1);
});

loadRequests(1);