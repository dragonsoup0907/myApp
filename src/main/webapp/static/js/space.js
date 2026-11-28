// 스페이스 화면: 위쪽 탭 전환(새로고침 없이), 업무 탭의 보드·목록 보기와 공통 필터
const TABS = ['tasks', 'summary', 'epics', 'members'];
const VIEW_KEY = 'taskView:' + SPACE_ID;    // 스페이스마다 마지막 보기를 기억한다

const Space = {
    tab: null,
    view: 'board',
    page: 1,
    // 공통 필터 + 보기별 필터. 주소(쿼리 문자열)와 같은 값을 갖는다
    filters: { keyword: '', epicId: '', importance: '', mine: false, due: '', swimlane: '', searchType: 'TITLE', status: '' },

    // 탭 열기. push가 true면 주소를 바꿔 뒤로 가기에 남긴다
    showTab(tab, push) {
        this.tab = tab;
        for (const name of TABS) {
            document.getElementById('tab-' + name).classList.toggle('hidden', name !== tab);
        }
        document.querySelectorAll('#tabs a').forEach(a => a.classList.toggle('active', a.dataset.tab === tab));
        this.updateUrl(push);
        if (tab === 'tasks') this.loadTasks();
        if (tab === 'summary') Summary.load();
        if (tab === 'epics') Epics.load();
        if (tab === 'members') Members.load();
    },

    // 업무 탭 내용: 보기에 따라 보드 또는 목록
    loadTasks() {
        document.querySelectorAll('[data-view]').forEach(b => b.classList.toggle('on', b.dataset.view === this.view));
        document.querySelectorAll('.board-only').forEach(el => el.classList.toggle('hidden', this.view !== 'board'));
        document.querySelectorAll('.list-only').forEach(el => el.classList.toggle('hidden', this.view !== 'list'));
        document.querySelectorAll('[data-due]').forEach(b => b.classList.toggle('on', b.dataset.due === this.filters.due));
        document.getElementById('boardView').classList.toggle('hidden', this.view !== 'board');
        document.getElementById('listView').classList.toggle('hidden', this.view !== 'list');
        if (this.view === 'board') {
            Board.load(this.filters);
        } else {
            TaskList.load(this.filters, this.page);
        }
    },

    // 보기 바꾸기. 걸어 둔 필터는 그대로
    setView(view) {
        this.view = view;
        this.page = 1;
        try { localStorage.setItem(VIEW_KEY, view); } catch (e) { /* 저장 못 해도 동작에는 문제없다 */ }
        this.updateUrl(false);
        this.loadTasks();
    },

    // 필터를 바꾸고 다시 불러오기
    applyFilters(changes) {
        Object.assign(this.filters, changes);
        this.page = 1;
        this.syncFilterInputs();
        this.updateUrl(false);
        this.loadTasks();
    },

    // 목록 페이지 이동
    changePage(page) {
        this.page = page;
        this.updateUrl(false);
        TaskList.load(this.filters, page);
    },

    // 다른 탭에서 업무 탭 목록 보기로 조건을 걸어 이동 (보드 완료 칸 링크, 요약 링크)
    openList(changes) {
        this.view = 'list';
        Object.assign(this.filters, changes);
        this.page = 1;
        this.syncFilterInputs();
        this.showTab('tasks', true);
    },

    // 에픽 탭에서 에픽을 누르면 업무 탭으로, 그 에픽만 (보기는 마지막에 쓴 보기)
    openEpic(epicId) {
        this.filters.epicId = String(epicId);
        this.page = 1;
        this.syncFilterInputs();
        this.showTab('tasks', true);
    },

    // 주소 만들기: /spaces/{id}/{tab}, 업무 탭은 보기와 필터를 쿼리 문자열로
    url() {
        let url = `${CTX}/spaces/${SPACE_ID}/${this.tab}`;
        if (this.tab !== 'tasks') return url;
        const params = new URLSearchParams({ view: this.view });
        for (const [key, value] of Object.entries(this.filters)) {
            if (value && !(key === 'searchType' && value === 'TITLE')) params.set(key, value);
        }
        if (this.page > 1) params.set('page', this.page);
        return url + '?' + params;
    },

    updateUrl(push) {
        const state = { tab: this.tab };
        if (push) {
            history.pushState(state, '', this.url());
        } else {
            history.replaceState(state, '', this.url());
        }
    },

    // 주소에서 탭·보기·필터 읽기 (처음 열 때, 뒤로 가기)
    readUrl() {
        const tab = location.pathname.split('/').pop();
        this.tab = TABS.includes(tab) ? tab : 'tasks';
        const params = new URLSearchParams(location.search);
        let savedView = null;
        try { savedView = localStorage.getItem(VIEW_KEY); } catch (e) { /* 없으면 보드 */ }
        this.view = params.get('view') || savedView || 'board';
        if (this.view !== 'list') this.view = 'board';
        for (const key of Object.keys(this.filters)) {
            if (key === 'mine') {
                this.filters.mine = params.get('mine') === 'true';
            } else {
                this.filters[key] = params.get(key) || (key === 'searchType' ? 'TITLE' : '');
            }
        }
        this.page = Number(params.get('page')) || 1;
        this.syncFilterInputs();
    },

    // 필터 값 → 입력칸
    syncFilterInputs() {
        document.getElementById('fKeyword').value = this.filters.keyword;
        document.getElementById('fEpic').value = this.filters.epicId;
        document.getElementById('fImportance').value = this.filters.importance;
        document.getElementById('fStatus').value = this.filters.status;
        document.getElementById('fSearchType').value = this.filters.searchType;
        document.getElementById('fMine').checked = this.filters.mine;
        document.getElementById('fSwimlane').value = this.filters.swimlane;
    },

    // 에픽 필터 선택 상자 채우기 (에픽 탭에서 바뀌면 다시 부른다)
    async loadEpicOptions() {
        try {
            const epics = await api('GET', `/spaces/${SPACE_ID}/epics`);
            document.getElementById('fEpic').innerHTML = '<option value="">에픽 전체</option>'
                + epics.map(e => `<option value="${e.id}">${esc(e.name)}</option>`).join('');
            document.getElementById('fEpic').value = this.filters.epicId;
        } catch (err) {
            showError(err);
        }
    }
};

// 스페이스 이름, 누르면 내 스페이스 목록
async function loadSpaceHead() {
    try {
        const space = await api('GET', '/spaces/' + SPACE_ID);
        document.getElementById('spaceName').textContent = space.name + ' ▾';
        document.title = space.name;
    } catch (err) {
        showError(err);
        location.href = CTX + '/spaces';
    }
}

document.getElementById('spaceName').addEventListener('click', async () => {
    const menu = document.getElementById('spaceMenu');
    if (!menu.classList.contains('hidden')) {
        menu.classList.add('hidden');
        return;
    }
    const spaces = await api('GET', '/spaces');
    menu.innerHTML = spaces.map(s => `<a href="${CTX}/spaces/${s.id}/tasks">${esc(s.name)}</a>`).join('')
        + `<a href="${CTX}/spaces" class="muted">스페이스 목록</a>`;
    menu.classList.remove('hidden');
});

// 탭 누르기
document.getElementById('tabs').addEventListener('click', (e) => {
    const tab = e.target.dataset.tab;
    if (!tab) return;
    e.preventDefault();
    document.getElementById('spaceMenu').classList.add('hidden');
    Space.showTab(tab, true);
});

// 뒤로 가기·앞으로 가기
window.addEventListener('popstate', () => {
    Space.readUrl();
    Space.showTab(Space.tab, false);
});

// 업무 탭 도구 모음
document.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => Space.setView(b.dataset.view)));
document.querySelectorAll('[data-due]').forEach(b => b.addEventListener('click', () => {
    // 같은 버튼을 다시 누르면 끈다
    Space.applyFilters({ due: Space.filters.due === b.dataset.due ? '' : b.dataset.due });
}));
document.getElementById('fSearch').addEventListener('click', () => Space.applyFilters({
    keyword: document.getElementById('fKeyword').value.trim(),
    searchType: document.getElementById('fSearchType').value
}));
document.getElementById('fKeyword').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') document.getElementById('fSearch').click();
});
document.getElementById('fEpic').addEventListener('change', (e) => Space.applyFilters({ epicId: e.target.value }));
document.getElementById('fImportance').addEventListener('change', (e) => Space.applyFilters({ importance: e.target.value }));
document.getElementById('fStatus').addEventListener('change', (e) => Space.applyFilters({ status: e.target.value }));
document.getElementById('fMine').addEventListener('change', (e) => Space.applyFilters({ mine: e.target.checked }));
document.getElementById('fSwimlane').addEventListener('change', (e) => {
    Space.filters.swimlane = e.target.value;
    Space.updateUrl(false);
    Board.render();    // 다시 받지 않고 묶음만 바꾼다
});

// 처음 열기
loadSpaceHead();
Space.readUrl();
Space.loadEpicOptions();
Space.showTab(INITIAL_TAB || Space.tab, false);
