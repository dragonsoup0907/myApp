// 멤버 탭: 목록, 초대·내보내기·주인 넘기기(주인), 나가기
const Members = {
    space: null,

    async load() {
        let members;
        try {
            [this.space, members] = await Promise.all([
                api('GET', '/spaces/' + SPACE_ID), api('GET', `/spaces/${SPACE_ID}/members`)]);
        } catch (err) {
            showError(err);
            return;
        }
        const isOwner = this.space.isOwner;
        document.getElementById('inviteForm').classList.toggle('hidden', !isOwner);
        document.getElementById('ownerTools').classList.toggle('hidden', !isOwner);

        document.getElementById('memberRows').innerHTML = members.map(m => `
            <tr>
                <td>${esc(m.name)}</td>
                <td>${esc(m.email)}</td>
                <td>${m.isOwner ? '주인' : ''}</td>
                <td>${isOwner && !m.isOwner
                    ? `<button type="button" data-kick="${m.memberId}" data-name="${esc(m.name)}">내보내기</button>` : ''}</td>
            </tr>`).join('');

        // 주인을 넘길 수 있는 사람 = 주인이 아닌 멤버
        document.getElementById('newOwner').innerHTML = members.filter(m => !m.isOwner)
            .map(m => `<option value="${m.memberId}">${esc(m.name)} (${esc(m.email)})</option>`).join('');
    }
};

// 초대: 수락 절차 없이 바로 멤버
document.getElementById('inviteForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('POST', `/spaces/${SPACE_ID}/members`, formToObject(e.target));
        e.target.reset();
        delete memberCache[SPACE_ID];
        Members.load();
    } catch (err) {
        showError(err);
    }
});

document.getElementById('memberRows').addEventListener('click', async (e) => {
    const id = e.target.dataset.kick;
    if (!id) return;
    if (!confirm(`${e.target.dataset.name}님을 내보낼까요? 쓴 업무와 맡은 업무는 그대로 남습니다.`)) return;
    try {
        await api('DELETE', `/spaces/${SPACE_ID}/members/${id}`);
        delete memberCache[SPACE_ID];
        Members.load();
    } catch (err) {
        showError(err);
    }
});

document.getElementById('ownerButton').addEventListener('click', async () => {
    const select = document.getElementById('newOwner');
    if (!select.value) return;
    if (!confirm(`${select.options[select.selectedIndex].text}에게 주인을 넘길까요?`)) return;
    try {
        await api('PATCH', `/spaces/${SPACE_ID}/owner`, { memberId: Number(select.value) });
        Members.load();
    } catch (err) {
        showError(err);
    }
});

document.getElementById('leaveButton').addEventListener('click', async () => {
    if (!confirm('스페이스에서 나갈까요?')) return;
    try {
        await api('DELETE', `/spaces/${SPACE_ID}/members/me`);
        location.href = CTX + '/spaces';
    } catch (err) {
        showError(err);   // 주인이면 "먼저 다른 멤버에게 주인을 넘기세요."
    }
});
