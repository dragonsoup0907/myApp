document.getElementById('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('POST', '/auth/login', formToObject(e.target));
        location.href = CTX + '/tasks';
    } catch (err) {
        showError(err);   // 5회 실패로 잠기면 "15분 후 자동으로 해제됩니다..." 안내가 나온다 (MEM-02)
    }
});