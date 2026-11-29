<%@ page pageEncoding="UTF-8" %>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
    body { font-family: sans-serif; margin: 20px; color: #222; }
    table { border-collapse: collapse; margin: 10px 0; }
    th, td { border: 1px solid #ccc; padding: 4px 8px; }
    a { color: #0b5cad; }
    .delay { color: red; font-weight: bold; }
    .muted { color: #888; font-size: 12px; }
    .left { color: #999; }
    .hidden { display: none !important; }

    /* 스페이스 탭 */
    .space-head { position: relative; margin: 6px 0; }
    .space-name { font-size: 20px; font-weight: bold; cursor: pointer; background: none; border: none; padding: 0; }
    .space-menu { position: absolute; z-index: 20; background: #fff; border: 1px solid #ccc; min-width: 220px; }
    .space-menu a { display: block; padding: 6px 10px; text-decoration: none; color: #222; }
    .space-menu a:hover { background: #f0f4fa; }
    .tabs { border-bottom: 1px solid #ddd; margin: 8px 0 12px; }
    .tabs a { display: inline-block; padding: 8px 14px; text-decoration: none; color: #555; border-bottom: 3px solid transparent; }
    .tabs a.active { color: #0b5cad; border-bottom-color: #0b5cad; font-weight: bold; }
    .toolbar { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; margin-bottom: 10px; }
    .toggle.on { background: #0b5cad; color: #fff; }

    /* 보드 */
    .lane-title { font-weight: bold; margin: 12px 0 4px; }
    .board { display: flex; gap: 10px; overflow-x: auto; align-items: flex-start; }
    .column { flex: 1 0 240px; background: #f4f5f7; border-radius: 6px; padding: 8px; min-height: 80px; }
    .column.drop { outline: 2px dashed #0b5cad; }
    .column h4 { margin: 0 0 8px; }
    .card { background: #fff; border-radius: 4px; padding: 8px; margin-bottom: 8px; box-shadow: 0 1px 2px rgba(0,0,0,.2); cursor: grab; }
    .card .epic { font-size: 11px; color: #6b4fbb; }
    .bar { background: #e5e7eb; height: 8px; border-radius: 4px; overflow: hidden; }
    .bar > span { display: block; height: 100%; background: #36b37e; }

    /* 요약 */
    .stat-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 10px; }
    .grid2 { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
    .box { border: 1px solid #ddd; border-radius: 6px; padding: 12px; background: #fff; }
    .box h3 { margin: 0 0 4px; font-size: 16px; }
    .box .desc { color: #666; font-size: 13px; margin: 0 0 10px; }
    .donut { width: 160px; height: 160px; border-radius: 50%; position: relative; }
    .donut .hole { position: absolute; inset: 30px; background: #fff; border-radius: 50%; display: flex; flex-direction: column; align-items: center; justify-content: center; }
    .legend span { display: inline-block; width: 10px; height: 10px; margin-right: 4px; }
    .activity { max-height: 320px; overflow-y: auto; }
    .activity .day { font-weight: bold; margin: 8px 0 4px; }
    .activity .item { padding: 4px 0; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
    .badge { display: inline-block; font-size: 11px; padding: 1px 6px; border-radius: 3px; background: #dfe1e6; }
    .badge.DONE { background: #e3fcef; color: #006644; }
    .badge.IN_PROGRESS { background: #deebff; color: #0747a6; }
    .wbar { display: flex; align-items: center; gap: 8px; margin: 4px 0; }
    .wbar .bar { flex: 1; height: 16px; }
    .wbar .bar > span { background: #8993a4; color: #fff; font-size: 11px; padding-left: 4px; }
    @media (max-width: 800px) { .stat-row, .grid2 { grid-template-columns: 1fr; } }

    /* 담당자 선택 */
    .picker { position: relative; display: inline-block; }
    .picker-list { position: absolute; z-index: 30; background: #fff; border: 1px solid #ccc; max-height: 220px; overflow-y: auto; min-width: 260px; }
    .picker-list div { padding: 5px 8px; cursor: pointer; }
    .picker-list div.active, .picker-list div:hover { background: #f0f4fa; }
    .epic-input { cursor: pointer; }
    dialog { border: 1px solid #ccc; border-radius: 6px; min-width: 420px; max-width: 90vw; }
    dialog .list div { padding: 6px; border-bottom: 1px solid #eee; cursor: pointer; }
    dialog .list div:hover { background: #f0f4fa; }
</style>
<%-- 앱이 / 가 아닌 주소(예: /taskhistory)에 배포돼도 JS의 주소가 맞도록 context path를 넘긴다 --%>
<script>const CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/common.js"></script>
