// 팀 목록을 API에서 받아 선택 목록을 채운다 (API-01)
api('GET', '/teams').then(teams => {
    document.getElementById('team').innerHTML = '<option value="">팀 선택</option>'
        + teams.map(t => `<option value="${t.code}">${esc(t.name)}</option>`).join('');
}).catch(showError);

document.getElementById('signupForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('POST', '/members', formToObject(e.target));
        alert('가입되었습니다. 로그인해 주세요.');
        location.href = CTX + '/login';
    } catch (err) {
        showError(err);
    }
});