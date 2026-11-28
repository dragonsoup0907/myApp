// 에픽 탭: 검색, 등록, 수정, 삭제(업무가 없을 때만). 이름을 누르면 그 에픽의 업무로
const Epics = {
    list: [],

    async load() {
        const keyword = document.getElementById('epicKeyword').value.trim();
        try {
            this.list = await api('GET', `/spaces/${SPACE_ID}/epics` + (keyword ? '?keyword=' + encodeURIComponent(keyword) : ''));
        } catch (err) {
            showError(err);
            return;
        }
        document.getElementById('epicRows').innerHTML = this.list.length === 0
            ? '<tr><td colspan="5">에픽이 없습니다.</td></tr>'
            : this.list.map((e, i) => {
                const percent = e.taskCount === 0 ? 0 : Math.round(e.doneCount / e.taskCount * 100);
                return `<tr>
                    <td><a href="#" data-open="${e.id}">${esc(e.name)}</a></td>
                    <td>${esc(e.description)}</td>
                    <td>${e.taskCount}</td>
                    <td style="min-width:140px"><div class="bar"><span style="width:${percent}%"></span></div>
                        <span class="muted">${e.doneCount}/${e.taskCount}</span></td>
                    <td><button type="button" data-edit="${i}">수정</button>
                        <button type="button" data-delete="${i}">삭제</button></td>
                </tr>`;
            }).join('');
    },

    async create() {
        const name = prompt('에픽 이름을 입력하세요.');
        if (name === null || name.trim() === '') return;
        const description = prompt('설명을 입력하세요. (없으면 비워 두세요)', '');
        try {
            await api('POST', `/spaces/${SPACE_ID}/epics`, { name: name.trim(), description: description || null });
            this.load();
            Space.loadEpicOptions();
        } catch (err) {
            showError(err);
        }
    },

    // 수정: 바뀐 항목만 보낸다
    async edit(epic) {
        const name = prompt('에픽 이름', epic.name);
        if (name === null) return;
        const description = prompt('설명 (지우려면 비워 두세요)', epic.description || '');
        if (description === null) return;
        const body = {};
        if (name.trim() !== epic.name) body.name = name.trim();
        if (description !== (epic.description || '')) body.description = description;
        if (Object.keys(body).length === 0) return;
        try {
            await api('PATCH', '/epics/' + epic.id, body);
            this.load();
            Space.loadEpicOptions();
        } catch (err) {
            showError(err);
        }
    },

    async remove(epic) {
        if (!confirm(`에픽 [${epic.name}]을 삭제할까요?`)) return;
        try {
            await api('DELETE', '/epics/' + epic.id);
            this.load();
            Space.loadEpicOptions();
        } catch (err) {
            showError(err);   // 업무가 남아 있으면 "업무를 다른 에픽으로 옮긴 뒤 삭제하세요."
        }
    }
};

document.getElementById('epicSearch').addEventListener('click', () => Epics.load());
document.getElementById('epicKeyword').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') Epics.load();
});
document.getElementById('epicCreate').addEventListener('click', () => Epics.create());
document.getElementById('epicRows').addEventListener('click', (e) => {
    const t = e.target;
    if (t.dataset.open) {
        e.preventDefault();
        Space.openEpic(t.dataset.open);
    }
    if (t.dataset.edit) Epics.edit(Epics.list[Number(t.dataset.edit)]);
    if (t.dataset.delete) Epics.remove(Epics.list[Number(t.dataset.delete)]);
});
