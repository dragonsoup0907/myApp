// 업무 탭 - 보드 보기: 칸 3개(대기중, 진행중, 완료), 카드를 끌어 다른 칸에 놓으면 상태가 바뀐다
// 칸 이름은 Jira 보드 칸처럼 짧게 쓴다 (상태 이름 LABELS.status의 "대기중"과 다름)
const COLUMN_NAMES = { WAITING: '대기', IN_PROGRESS: '진행 중', DONE: '완료' };
const IMPORTANCE_ORDER = ['HIGH', 'MEDIUM', 'LOW'];

const Board = {
    data: null,

    async load(filters) {
        const params = new URLSearchParams();
        for (const key of ['epicId', 'importance', 'keyword', 'due']) {
            if (filters[key]) params.set(key, filters[key]);
        }
        if (filters.mine) params.set('mine', 'true');
        try {
            this.data = await api('GET', `/spaces/${SPACE_ID}/board?` + params);
        } catch (err) {
            showError(err);
            return;
        }
        this.render();
    },

    // 스윔레인에 따라 가로 줄로 묶어서 그린다
    render() {
        if (!this.data) return;
        const swimlane = Space.filters.swimlane;
        const allCards = this.data.columns.flatMap(c => c.cards);
        const box = document.getElementById('boardView');

        let html = '';
        for (const lane of this.lanes(allCards, swimlane)) {
            if (swimlane) {
                html += `<div class="lane-title">${lane.title} <span class="muted">${lane.cards.length}건</span></div>`;
            }
            html += '<div class="board">' + this.data.columns.map(column => {
                const cards = lane.cards.filter(card => card.status === column.column);
                return `<div class="column" data-status="${column.column}">
                    <h4>${COLUMN_NAMES[column.column]} <span class="muted">${cards.length}</span></h4>
                    ${cards.length === 0 ? '<p class="muted">업무가 없습니다.</p>' : cards.map(c => this.cardHtml(c)).join('')}
                </div>`;
            }).join('') + '</div>';
        }
        html += `<p class="muted">완료 칸은 최근 14일 안에 수정된 업무만 보여 줍니다.
                 <a href="#" id="olderDone">그 이전 업무는 목록에서 확인</a></p>`;
        box.innerHTML = html;

        document.getElementById('olderDone').addEventListener('click', (e) => {
            e.preventDefault();
            Space.openList({ status: 'DONE' });
        });
        this.bindDragAndDrop(box);
    },

    // 가로 줄 나누기: 없음이면 한 줄, 에픽·담당자는 이름순, 중요도는 상→하
    lanes(cards, swimlane) {
        if (!swimlane) return [{ title: '', cards }];
        const groups = new Map();
        for (const card of cards) {
            let key, title;
            if (swimlane === 'epic') {
                key = card.epic.name;
                title = esc(card.epic.name);
            } else if (swimlane === 'assignee') {
                key = card.assignee.name + '#' + card.assignee.id;
                title = personHtml(card.assignee);
            } else {
                key = IMPORTANCE_ORDER.indexOf(card.importance);
                title = '중요도 ' + label('importance', card.importance);
            }
            if (!groups.has(key)) groups.set(key, { key, title, cards: [] });
            groups.get(key).cards.push(card);
        }
        return [...groups.values()].sort((a, b) => a.key < b.key ? -1 : a.key > b.key ? 1 : 0);
    },

    cardHtml(c) {
        // 진행도 막대: 하위 작업이 있으면 "2/5", 없으면 완료일 때만 100%
        let progress = '';
        if (c.subtaskTotal > 0) {
            progress = `<div class="bar"><span style="width:${c.progress}%"></span></div>
                        <span class="muted">하위 작업 ${c.subtaskDone}/${c.subtaskTotal}</span>`;
        } else if (c.status === 'DONE') {
            progress = '<span class="muted">100%</span>';
        }
        return `<div class="card" draggable="true" data-id="${c.id}" data-status="${c.status}" data-version="${c.version}"
                     data-open="${c.subtaskTotal - c.subtaskDone}">
            <div class="epic">${esc(c.epic.name)}</div>
            <a href="${CTX}/tasks/${c.id}">${esc(c.title)}</a>
            <div class="muted">${label('importance', c.importance)} · ${personHtml(c.assignee)}</div>
            ${progress}
            <div class="muted">${c.dueDate}
                <span class="${c.dDay === 'delay' ? 'delay' : ''}">${c.dDay ?? ''}</span></div>
        </div>`;
    },

    bindDragAndDrop(box) {
        box.querySelectorAll('.card').forEach(card => {
            card.addEventListener('dragstart', (e) => {
                e.dataTransfer.setData('text/plain', card.dataset.id);
                e.dataTransfer.effectAllowed = 'move';
            });
        });
        box.querySelectorAll('.column').forEach(column => {
            column.addEventListener('dragover', (e) => {
                e.preventDefault();
                column.classList.add('drop');
            });
            column.addEventListener('dragleave', () => column.classList.remove('drop'));
            column.addEventListener('drop', (e) => {
                e.preventDefault();
                column.classList.remove('drop');
                const card = box.querySelector(`.card[data-id="${e.dataTransfer.getData('text/plain')}"]`);
                if (card) this.move(card, column);
            });
        });
    },

    // 카드를 다른 칸에 놓았을 때: 같은 칸이면 아무것도 안 함, 실패하면 보드를 다시 불러와 원래대로
    async move(card, column) {
        const status = column.dataset.status;
        if (card.dataset.status === status) return;

        // 미완료 하위 작업이 남은 업무를 완료로 옮기면 확인
        const open = Number(card.dataset.open);
        if (status === 'DONE' && open > 0
            && !confirm(`미완료 하위 작업 ${open}개가 남아 있습니다. 완료할까요?`)) {
            return;
        }

        // 응답을 기다리지 않고 카드를 먼저 옮겨서 바로 반응하게 보이고, 끝나면 서버 값으로 다시 그린다 (실패하면 원래 칸으로 돌아감)
        column.appendChild(card);
        try {
            await api('PATCH', '/tasks/' + card.dataset.id, { status, version: Number(card.dataset.version) });
        } catch (err) {
            showError(err);
        }
        this.load(Space.filters);
    }
};
