// 스페이스 목록: 만들기, 이름 변경, 삭제 (이름 변경·삭제는 주인만)
let deleting = null;   // 삭제하려는 스페이스

async function loadSpaces() {
    let spaces;
    try {
        spaces = await api('GET', '/spaces');
    } catch (err) {
        showError(err);
        return;
    }
    const box = document.getElementById('spaces');
    if (spaces.length === 0) {
        box.innerHTML = '<p>스페이스를 만들어 보세요. 함께 일할 사람을 이메일로 초대할 수 있습니다.</p>';
        return;
    }
    box.innerHTML = spaces.map(s => `
        <div class="box space-card" data-id="${s.id}">
            <h3>${esc(s.name)}</h3>
            <p class="desc">주인 ${esc(s.ownerName)} · 멤버 ${s.memberCount}명</p>
            ${s.isOwner ? `
                <button type="button" class="menu-button" data-menu="${s.id}">⋯</button>
                <div class="menu hidden" id="menu-${s.id}">
                    <button type="button" data-rename="${s.id}" data-name="${esc(s.name)}">이름 변경</button>
                    <button type="button" data-delete="${s.id}">삭제</button>
                </div>` : ''}
        </div>`).join('');
}

// 카드 누르면 그 스페이스의 업무 탭으로, ⋯ 메뉴는 이름 변경·삭제
document.getElementById('spaces').addEventListener('click', (e) => {
    const target = e.target;
    if (target.dataset.menu) {
        document.getElementById('menu-' + target.dataset.menu).classList.toggle('hidden');
        return;
    }
    if (target.dataset.rename) {
        renameSpace(target.dataset.rename, target.dataset.name);
        return;
    }
    if (target.dataset.delete) {
        openDelete(target.dataset.delete);
        return;
    }
    const card = target.closest('.space-card');
    if (card) location.href = `${CTX}/spaces/${card.dataset.id}/tasks`;
});

// 새 스페이스: 만들면 그 스페이스로 바로 이동
document.getElementById('createButton').addEventListener('click', async () => {
    const name = prompt('스페이스 이름을 입력하세요.');
    if (name === null || name.trim() === '') return;
    try {
        const result = await api('POST', '/spaces', { name: name.trim() });
        location.href = `${CTX}/spaces/${result.id}/tasks`;
    } catch (err) {
        showError(err);
    }
});

async function renameSpace(spaceId, currentName) {
    const name = prompt('새 이름을 입력하세요.', currentName);
    if (name === null || name.trim() === '' || name.trim() === currentName) return;
    try {
        await api('PATCH', '/spaces/' + spaceId, { name: name.trim() });
        loadSpaces();
    } catch (err) {
        showError(err);
    }
}

// 삭제 확인창: 지워질 건수를 보여 주고 이름을 입력받는다
async function openDelete(spaceId) {
    try {
        deleting = await api('GET', '/spaces/' + spaceId);
    } catch (err) {
        showError(err);
        return;
    }
    document.getElementById('deleteMessage').textContent =
        `스페이스 [${deleting.name}]을 삭제하면 에픽 ${deleting.epicCount}개, 업무 ${deleting.taskCount}건, `
        + `하위 작업 ${deleting.subtaskCount}건과 모든 히스토리가 삭제되며 되돌릴 수 없습니다. `
        + '확인을 위해 스페이스 이름을 입력하세요.';
    const input = document.getElementById('deleteConfirm');
    input.value = '';
    document.getElementById('deleteButton').disabled = true;
    document.getElementById('deleteDialog').showModal();
    input.focus();
}

document.getElementById('deleteConfirm').addEventListener('input', (e) => {
    document.getElementById('deleteButton').disabled = e.target.value !== deleting.name;
});

document.getElementById('deleteButton').addEventListener('click', async () => {
    try {
        await api('DELETE', '/spaces/' + deleting.id);
        document.getElementById('deleteDialog').close();
        alert('삭제되었습니다.');
        loadSpaces();
    } catch (err) {
        showError(err);
    }
});

loadSpaces();
