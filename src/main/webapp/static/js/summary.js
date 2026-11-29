// 요약 탭: 맨 위 카드 4개, 상태 개요, 최근 활동, 팀 업무량, 주간보고, 차주 계획
const STATUS_COLORS = { WAITING: '#8993a4', IN_PROGRESS: '#4c9aff', DONE: '#36b37e' };

const Summary = {
    activities: [],
    loadingMore: false,
    noMore: false,

    async load() {
        let data;
        try {
            data = await api('GET', `/spaces/${SPACE_ID}/summary`);
        } catch (err) {
            showError(err);
            return;
        }
        const r = data.recent;
        document.getElementById('tab-summary').innerHTML = `
            <div class="stat-row">
                ${this.statBox('✓', r.completed + '개 완료함', '지난 7일')}
                ${this.statBox('✎', r.updated + '개 업데이트함', '지난 7일')}
                ${this.statBox('＋', r.created + '개 만듦', '지난 7일')}
                ${this.statBox('▦', r.dueSoon + '개 마감 예정', '다음 7일 이내')}
            </div>
            <div class="grid2">
                <div class="box">
                    <h3>상태 개요</h3>
                    <p class="desc">업무의 상태 스냅샷을 확인하세요. <a href="#" id="allTasks">모든 업무 보기</a></p>
                    ${this.donutHtml(data.statusCounts)}
                </div>
                <div class="box">
                    <h3>최근 활동</h3>
                    <p class="desc">스페이스에서 일어나는 최신 정보를 파악하세요.</p>
                    <div class="activity" id="activityBox"></div>
                </div>
                <div class="box">
                    <h3>팀 업무량</h3>
                    <p class="desc">팀원별 업무 분배를 봅니다. (완료되지 않은 업무)</p>
                    ${this.workloadHtml(data.workload)}
                </div>
                <div class="box">
                    <h3>주간보고</h3>
                    <p class="desc">이번 주에 완료한 업무를 모아 보고서로 만듭니다.</p>
                    ${this.weeklyHtml(data.weekly)}
                </div>
                <div class="box">
                    <h3>차주 계획</h3>
                    <p class="desc">다음 주가 마감인 업무를 모아 계획으로 만듭니다.</p>
                    ${this.planHtml(data.nextWeek)}
                </div>
            </div>`;

        document.getElementById('allTasks').addEventListener('click', (e) => {
            e.preventDefault();
            Space.openList({ status: '' });
        });
        document.getElementById('openWeekly').addEventListener('click', () => Weekly.open());
        document.getElementById('openPlan').addEventListener('click', () => NextWeekPlan.open());

        // 최근 활동: 처음 20건, 끝까지 내리면 20건씩 더
        this.activities = data.activities;
        this.noMore = data.activities.length < 20;   // 20건보다 적게 왔으면 더 없다
        this.renderActivities();
        document.getElementById('activityBox').addEventListener('scroll', (e) => {
            const box = e.target;
            // 바닥에서 20px 안쪽까지 내려오면 미리 불러온다 (정확히 바닥에 닿아야만 불러오면 잘 안 걸린다)
            if (box.scrollTop + box.clientHeight >= box.scrollHeight - 20) this.loadMore();
        });
    },

    statBox(icon, title, sub) {
        return `<div class="box"><b>${icon} ${title}</b><div class="muted">${sub}</div></div>`;
    },

    // 도넛: 상태별 비율을 conic-gradient로, 가운데에 전체 건수
    donutHtml(statusCounts) {
        const total = statusCounts.reduce((sum, s) => sum + s.count, 0);
        if (total === 0) return '<p class="muted">업무가 없습니다.</p>';
        let start = 0;
        const stops = statusCounts.map(s => {
            const end = start + s.count / total * 100;
            const stop = `${STATUS_COLORS[s.status]} ${start}% ${end}%`;
            start = end;
            return stop;
        }).join(', ');
        return `<div style="display:flex;gap:20px;align-items:center">
            <div class="donut" style="background:conic-gradient(${stops})">
                <div class="hole"><b style="font-size:24px">${total}</b><span class="muted">총 업무 수</span></div>
            </div>
            <div class="legend">${statusCounts.map(s =>
                `<div><span style="background:${STATUS_COLORS[s.status]}"></span>${label('status', s.status)}: ${s.count}</div>`).join('')}
            </div>
        </div>`;
    },

    workloadHtml(workload) {
        if (workload.length === 0) return '<p class="muted">업무가 없습니다.</p>';
        return workload.map(w => `
            <div class="wbar">
                <span style="width:110px">${esc(w.name)}${w.left ? ' <span class="left">(나감)</span>' : ''}</span>
                <div class="bar"><span style="width:${w.percent}%">${w.percent}%</span></div>
                <span class="muted">${w.count}건</span>
            </div>`).join('');
    },

    weeklyHtml(weekly) {
        const titles = weekly.myDoneTitles;
        const shown = titles.slice(0, 5).map(t => '· ' + esc(t)).join('<br>');
        const more = titles.length > 5 ? `<br><span class="muted">외 ${titles.length - 5}건</span>` : '';
        return `<p><b>${shortDate(weekly.weekStart)} ~ ${shortDate(weekly.weekEnd)}</b> · 완료 ${titles.length}건</p>
            <p>${titles.length === 0 ? '<span class="muted">이번 주에 완료한 업무가 없습니다.</span>' : shown + more}</p>
            <button type="button" id="openWeekly">주간보고 작성</button>`;
    },

    planHtml(plan) {
        const titles = plan.myPlanTitles;
        const shown = titles.slice(0, 5).map(t => '· ' + esc(t)).join('<br>');
        const more = titles.length > 5 ? `<br><span class="muted">외 ${titles.length - 5}건</span>` : '';
        return `<p><b>${shortDate(plan.weekStart)} ~ ${shortDate(plan.weekEnd)}</b> · 마감 ${titles.length}건</p>
            <p>${titles.length === 0 ? '<span class="muted">다음 주가 마감인 업무가 없습니다.</span>' : shown + more}</p>
            <button type="button" id="openPlan">차주 계획 작성</button>`;
    },

    // 날짜별로 묶어서 그린다 (오늘 / 어제 / 11월 25일)
    renderActivities() {
        const box = document.getElementById('activityBox');
        if (this.activities.length === 0) {
            box.innerHTML = '<p class="muted">업무가 없습니다.</p>';
            return;
        }
        let html = '';
        let lastDay = null;
        for (const a of this.activities) {
            const day = dayLabel(a.createdAt);
            if (day !== lastDay) {
                html += `<div class="day">${day}</div>`;
                lastDay = day;
            }
            html += `<div class="item">${activityText(a)}<div class="muted">${relativeTime(a.createdAt)}</div></div>`;
        }
        box.innerHTML = html;
    },

    // 마지막으로 받은 항목 다음부터 20건 더
    async loadMore() {
        if (this.loadingMore || this.noMore || this.activities.length === 0) return;
        this.loadingMore = true;
        const last = this.activities[this.activities.length - 1];
        try {
            const more = await api('GET', `/spaces/${SPACE_ID}/summary/activities?beforeId=${last.id}`);
            this.activities = this.activities.concat(more);
            this.noMore = more.length < 20;
            this.renderActivities();
        } catch (err) {
            showError(err);
        } finally {
            this.loadingMore = false;
        }
    }
};

// 최근 활동 한 줄 문장
function activityText(a) {
    const task = `[<a href="${CTX}/tasks/${a.taskId}">${esc(a.taskTitle)}</a>]`;
    const badge = `<span class="badge ${a.taskStatus}">${label('status', a.taskStatus)}</span>`;
    let text;
    if (a.action === 'CREATE') {
        text = `${task} 업무를 등록했습니다`;
    } else if (a.field === 'CONTENT') {
        text = `${task}의 업무 내용을 수정했습니다`;
    } else if (a.field.startsWith('SUBTASK')) {
        text = `${task}에서 ${historyText(a, false)}`;
    } else {
        const field = label('field', a.field);
        const after = valueText(a.field, a.afterValue);
        text = `${task}의 ${field}${eulReul(field)} ${esc(valueText(a.field, a.beforeValue))} → `
            + `${esc(after)}${euRo(after)} 바꿨습니다`;
    }
    return `<b>${esc(a.actorName)}</b>님이 ${text} ${badge}`;
}

// "2026-11-23" → "11/23(월)"
function shortDate(date) {
    const d = new Date(date + 'T00:00:00');
    return `${d.getMonth() + 1}/${d.getDate()}(${'일월화수목금토'[d.getDay()]})`;
}

// 주간보고 창 (내 업무): 주 이동, 하위 작업 포함, 복사
const Weekly = {
    weekStart: null,      // 지금 보고 있는 주의 월요일 (yyyy-MM-dd)
    thisWeekStart: null,  // 이번 주 월요일 (다음 주 버튼 막기)
    data: null,

    async open() {
        this.weekStart = null;
        document.getElementById('copied').textContent = '';
        document.getElementById('weeklyDialog').showModal();
        await this.load();
    },

    async load() {
        const query = this.weekStart ? '?weekStart=' + this.weekStart : '';
        try {
            this.data = await api('GET', `/spaces/${SPACE_ID}/weekly-report` + query);
        } catch (err) {
            showError(err);
            return;
        }
        this.weekStart = this.data.weekStart;
        if (!this.thisWeekStart) this.thisWeekStart = this.data.weekStart;
        document.getElementById('weekRange').textContent = `${this.data.weekStart} ~ ${this.data.weekEnd}`;
        document.getElementById('nextWeek').disabled = this.weekStart >= this.thisWeekStart;
        this.render();
    },

    // 보고서 글자 만들기 (입력칸에서 고친 뒤 복사할 수 있다)
    render() {
        const includeSubtasks = document.getElementById('includeSubtasks').checked;
        const d = this.data;
        const lines = [`${d.weekStart} ~ ${d.weekEnd}`];

        if (d.tasks.length === 0) {
            lines.push('이번 주에 완료한 업무가 없습니다.');
        } else {
            this.appendItems(lines, d.tasks, includeSubtasks);
        }
        document.getElementById('weeklyText').value = lines.join('\n');
    },

    // "1. 제목" 아래에 완료한 하위 작업을 한 줄에 하나씩 "   - 하위 작업"
    appendItems(lines, items, includeSubtasks) {
        items.forEach((item, i) => {
            lines.push(`${i + 1}. ${item.title}`);
            if (includeSubtasks) {
                for (const subtask of item.doneSubtasks) {
                    lines.push(`   - ${subtask}`);
                }
            }
        });
    },

    // 월요일 날짜를 7일 앞뒤로
    move(days) {
        const d = new Date(this.weekStart + 'T00:00:00');
        d.setDate(d.getDate() + days);
        this.weekStart = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
        this.load();
    }
};

document.getElementById('prevWeek').addEventListener('click', () => Weekly.move(-7));
document.getElementById('nextWeek').addEventListener('click', () => Weekly.move(7));
document.getElementById('includeSubtasks').addEventListener('change', () => Weekly.render());
document.getElementById('copyButton').addEventListener('click', async () => {
    if (await copyText(document.getElementById('weeklyText'))) {
        const copied = document.getElementById('copied');
        copied.textContent = '복사했습니다.';
        setTimeout(() => copied.textContent = '', 2000);
    }
});

// 차주 계획 창 (내 업무): 하위 작업 포함, 복사. 주는 항상 다음 주
const NextWeekPlan = {
    data: null,

    async open() {
        document.getElementById('planCopied').textContent = '';
        document.getElementById('planDialog').showModal();
        try {
            this.data = await api('GET', `/spaces/${SPACE_ID}/next-week-plan`);
        } catch (err) {
            showError(err);
            return;
        }
        this.render();
    },

    // 계획 글자 만들기: "1. 제목" 아래에 남은 하위 작업을 한 줄에 하나씩 "   - 하위 작업"
    render() {
        const includeSubtasks = document.getElementById('planIncludeSubtasks').checked;
        const d = this.data;
        const lines = [`${d.weekStart} ~ ${d.weekEnd}`];
        if (d.tasks.length === 0) {
            lines.push('다음 주가 마감인 업무가 없습니다.');
        }
        d.tasks.forEach((item, i) => {
            lines.push(`${i + 1}. ${item.title}`);
            if (includeSubtasks) {
                for (const subtask of item.openSubtasks) {
                    lines.push(`   - ${subtask}`);
                }
            }
        });
        document.getElementById('planText').value = lines.join('\n');
    }
};

document.getElementById('planIncludeSubtasks').addEventListener('change', () => NextWeekPlan.render());
document.getElementById('planCopyButton').addEventListener('click', async () => {
    if (await copyText(document.getElementById('planText'))) {
        const copied = document.getElementById('planCopied');
        copied.textContent = '복사했습니다.';
        setTimeout(() => copied.textContent = '', 2000);
    }
});
