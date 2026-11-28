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
