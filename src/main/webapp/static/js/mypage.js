// 마이페이지: 정보 수정, 비밀번호 변경
let me;
const profileForm = document.getElementById('profileForm');

async function init() {
    try {
        me = await api('GET', '/members/me');
    } catch (err) {
        showError(err);
        return;
    }
    renderProfile();
}

function renderProfile() {
    profileForm.elements['name'].value = me.name;
    profileForm.elements['email'].value = me.email;
    profileForm.elements['currentPassword'].value = '';
    toggleCurrentPassword();
}

// 이메일을 바꾸면 현재 비밀번호 칸을 보여 준다
function toggleCurrentPassword() {
    const changed = profileForm.elements['email'].value.trim().toLowerCase() !== me.email;
    document.getElementById('currentPasswordRow').style.display = changed ? '' : 'none';
    profileForm.elements['currentPassword'].required = changed;
}
profileForm.elements['email'].addEventListener('input', toggleCurrentPassword);

// 정보 수정: 바뀐 항목만 보낸다
profileForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const values = formToObject(e.target);
    const body = {};
    if (values.name !== me.name) body.name = values.name;
    if (values.email.trim().toLowerCase() !== me.email) {
        body.email = values.email;
        body.currentPassword = values.currentPassword;
    }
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

init();
