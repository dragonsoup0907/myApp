// 계정 잠금 해제 (API-10, MEM-07)
document.getElementById('unlockForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const employeeNo = e.target.elements['employeeNo'].value.trim();
    try {
        await api('POST', '/members/' + encodeURIComponent(employeeNo) + '/unlock');
        alert(employeeNo + ' 계정의 잠금을 해제했습니다.');
        e.target.reset();
    } catch (err) {
        showError(err);   // 없는 사원번호면 404
    }
});