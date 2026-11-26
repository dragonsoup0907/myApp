// 마이페이지: 정보 수정(API-06), 비밀번호 변경(API-07), 권한 요청(API-08), 팀 변경 요청(API-09), 내 요청 내역(API-17)
let me;
let teams = [];

function teamName(code) {
    const team = teams.find(t => t.code === code);
    return team ? team.name : code;
}

async function init() {
    try {
        [me, teams] = await Promise.all([api('GET', '/members/me'), api('GET', '/teams')]);
    } catch (err) {
        showError(err);
        return;
    }
    renderProfile();
    loadMyRequests(1);
}

function renderProfile() {
    document.getElementById('employeeNo').textContent = me.employeeNo;
    document.getElementById('currentTeam').textContent = teamName(me.team);

    const profileForm = document.getElementById('profileForm');
    profileForm.elements['name'].value = me.name;
    profileForm.elements['email'].value = me.email;

    // 관리자가 아니면 부여 요청, 관리자면 해제 요청 (MEM-05)
    document.getElementById('roleRequestTitle').textContent = me.isAdmin ? '관리자 권한 해제 요청' : '관리자 권한 부여 요청';

    // 현재 팀은 선택 목록에서 뺀다
    document.getElementById('team').innerHTML = teams
        .filter(t => t.code !== me.team)
        .map(t => `<option value="${t.code}">${esc(t.name)}</option>`).join('');
}

async function loadMyRequests(page) {
    try {
        const data = await api('GET', '/members/me/requests?page=' + page);
        document.getElementById('requestRows').innerHTML = data.content.length === 0
            ? '<tr><td colspan="6">요청 내역이 없습니다.</td></tr>'
            : data.content.map(r => `
                <tr>
                    <td>${label('requestType', r.type)}</td>
                    <td>${fmt(r.createdAt)}</td>
                    <td>${label('requestStatus', r.status)}</td>
                    <td>${esc(r.decidedByName)}</td>
                    <td>${fmt(r.decidedAt)}</td>
                    <td>${esc(r.rejectReason)}</td>
                </tr>`).join('');
        renderPaging(document.getElementById('requestPaging'), data, loadMyRequests);
    } catch (err) {
        showError(err);
    }
}

// 정보 수정: 바뀐 항목만 보낸다
document.getElementById('profileForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const values = formToObject(e.target);
    const body = {};
    if (values.name !== me.name) body.name = values.name;
    if (values.email !== me.email) body.email = values.email;
    if (Object.keys(body).length === 0) {
        alert('바뀐 항목이 없습니다.');
        return;
    }
    try {
        me = await api('PATCH', '/members/me', body);
        renderProfile();
        alert('저장되었습니다.');
    } catch (err) {
        showError(err);
    }
});

document.getElementById('passwordForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('PATCH', '/members/me/password', formToObject(e.target));
        alert('비밀번호가 변경되었습니다.');
        e.target.reset();
    } catch (err) {
        showError(err);
    }
});

document.getElementById('roleForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('POST', '/members/me/role-requests', formToObject(e.target));
        alert('요청했습니다. 관리자가 승인하면 반영됩니다.');
        e.target.reset();
        loadMyRequests(1);
    } catch (err) {
        showError(err);
    }
});

document.getElementById('teamForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('POST', '/members/me/team-requests', formToObject(e.target));
        alert('요청했습니다. 관리자가 승인하면 팀이 바뀝니다.');
        e.target.reset();
        loadMyRequests(1);
    } catch (err) {
        showError(err);
    }
});

init();