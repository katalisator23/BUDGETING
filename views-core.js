// NeracaKu v4 — Core Views: Analitik, Riwayat Transaksi, Rekening & Saldo, Tabungan & Pos
(() => {
  'use strict';
  const S = window.NeracaKuState;

  const SVG = {
    downLeft: '<svg viewBox="0 0 24 24" class="icon"><path d="M17 7 7 17M17 17H7V7"/></svg>',
    upRight: '<svg viewBox="0 0 24 24" class="icon"><path d="M7 17 17 7M7 7h10v10"/></svg>',
    swap: '<svg viewBox="0 0 24 24" class="icon"><path d="M16 3l4 4-4 4M20 7H4M8 21l-4-4 4-4M4 17h16"/></svg>',
    trash: '<svg viewBox="0 0 24 24" class="icon" style="width:17px;height:17px"><path d="M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14"/></svg>',
    edit: '<svg viewBox="0 0 24 24" class="icon" style="width:17px;height:17px"><path d="M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>',
    calendar: '<svg viewBox="0 0 24 24" class="icon" style="width:18px;height:18px"><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/></svg>',
    chevronLeft: '<svg viewBox="0 0 24 24" class="icon"><path d="M15 18l-6-6 6-6"/></svg>',
    chevronRight: '<svg viewBox="0 0 24 24" class="icon"><path d="M9 18l6-6-6-6"/></svg>',
    plus: '<svg viewBox="0 0 24 24" class="icon" style="width:17px;height:17px"><path d="M12 5v14M5 12h14"/></svg>',
    wallet: '<svg viewBox="0 0 24 24" class="icon"><path d="M21 12V7a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-3"/><path d="M16 12h5"/></svg>',
    trend: '<svg viewBox="0 0 24 24" class="icon"><path d="M3 17l6-6 4 4 8-8"/><path d="M14 7h7v7"/></svg>',
    scale: '<svg viewBox="0 0 24 24" class="icon"><path d="M4 19h16M6 16V8M12 16V5M18 16v-6"/></svg>',
    ratio: '<svg viewBox="0 0 24 24" class="icon"><path d="M12 20V10M18 20V4M6 20v-4"/></svg>',
    target: '<svg viewBox="0 0 24 24" class="icon"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1.5"/></svg>',
    pie: '<svg viewBox="0 0 24 24" class="icon"><circle cx="12" cy="12" r="9"/><path d="M12 3v9l6.5 3.8"/></svg>',
    repeat: '<svg viewBox="0 0 24 24" class="icon"><path d="M21 12a9 9 0 1 1-3-6.7L21 8"/><path d="M21 3v5h-5"/></svg>',
    budget: '<svg viewBox="0 0 24 24" class="icon"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M9 10v10"/></svg>',
    settings: '<svg viewBox="0 0 24 24" class="icon"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M4.93 4.93l2.12 2.12M16.95 16.95l2.12 2.12M2 12h3M19 12h3M4.93 19.07l2.12-2.12M16.95 7.05l2.12-2.12"/></svg>',
    alert: '<svg viewBox="0 0 24 24" class="icon" style="width:18px;height:18px"><path d="M12 9v4M12 17h.01M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0Z"/></svg>'
  };

  function renderMonthBar(selectedMonth) {
    return `
      <div class="month-bar">
        <button class="icon-btn" data-month-shift="-1" aria-label="Bulan sebelumnya" type="button">${SVG.chevronLeft}</button>
        <button class="month-pill" data-action="open-month-picker" type="button">${SVG.calendar}<span>${S.esc(S.formatMonthFull(selectedMonth))}</span></button>
        <button class="icon-btn" data-month-shift="1" aria-label="Bulan berikutnya" type="button">${SVG.chevronRight}</button>
      </div>
    `;
  }

  function renderEmptyMonthBanner(selectedMonth, txCount) {
    const latestYm = S.getLatestTxMonth();
    if (txCount > 0 || !latestYm || latestYm === selectedMonth) return '';
    return `
      <div class="banner-warn">
        <span>Belum ada transaksi di <strong>${S.esc(S.formatMonthFull(selectedMonth))}</strong>.</span>
        <button class="btn btn-lime btn-sm" data-jump-month="${S.esc(latestYm)}" type="button">Loncat ke ${S.esc(S.formatMonthFull(latestYm))}</button>
      </div>
    `;
  }

  function renderFindingsPanel(nw) {
    const alerts = S.getUpcomingBillAlerts();
    const negs = nw.negativeLiquidAccounts;
    const items = [];

    negs.forEach((acc) => {
      items.push(`
        <div class="banner-danger">
          <div class="row-gap min-0" style="flex:1">
            ${SVG.alert}
            <span>Saldo <strong>${S.esc(acc.name)}</strong> negatif (<strong class="tabular">${S.formatRp(acc.balance)}</strong>).</span>
          </div>
          <div class="row-gap">
            <button class="btn btn-lime btn-xs" data-quick-topup="${S.esc(acc.id)}" type="button">+ Catat Top-Up</button>
            <button class="btn btn-surface btn-xs" data-fix-paylater="${S.esc(acc.id)}" type="button">Ubah ke PayLater</button>
          </div>
        </div>
      `);
    });

    alerts.forEach((b) => {
      const badgeCls = b.level === 'overdue' ? 'status-kritis' : (b.level === 'h7' ? 'status-kritis' : 'status-waspada');
      items.push(`
        <div class="list-item">
          <div class="list-item-left">
            <span class="status-pill ${badgeCls}">${S.esc(b.label)}</span>
            <div class="list-item-meta">
              <div class="list-item-title">${S.esc(b.name)}</div>
              <div class="list-item-sub tabular">Jatuh tempo ${S.esc(S.formatDateShortId(b.dueDate))} • ${S.formatRp(b.annualAmount)} (sisihan ${S.formatRp(Math.round(b.annualAmount / 12))}/bln)</div>
            </div>
          </div>
          <button class="btn btn-lime btn-xs" data-pay-annual="${S.esc(b.id)}" type="button">Catat Pembayaran</button>
        </div>
      `);
    });

    if (!items.length) {
      return `
        <section class="card">
          <div class="row-between">
            <h2 class="section-title" style="margin:0">Catatan &amp; Temuan</h2>
            <span class="status-pill status-sehat">Semua Aman</span>
          </div>
          <p class="muted" style="margin:8px 0 0">Tidak ada saldo negatif atau tagihan tahunan yang mendekati jatuh tempo (≤ 30 hari).</p>
        </section>
      `;
    }

    return `
      <section class="card" style="display:flex;flex-direction:column;gap:10px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Catatan &amp; Temuan (${items.length})</h2>
          <button class="btn btn-surface btn-xs" data-nav="recurring" type="button">Kelola Jadwal</button>
        </div>
        ${items.join('')}
      </section>
    `;
  }

  function buildStreamPath(points, baselineYs) {
    // Creates a smooth symmetric cubic bezier closed polygon between upper points and lower baselineYs
    const smoothLine = (pts, reverse = false) => {
      const list = reverse ? [...pts].reverse() : pts;
      let d = '';
      for (let i = 0; i < list.length; i++) {
        const [x, y] = list[i];
        if (i === 0) {
          d += `${reverse ? 'L' : 'M'}${x.toFixed(1)},${y.toFixed(1)}`;
        } else {
          const [px, py] = list[i - 1];
          const cx = (px + x) / 2;
          d += ` C${cx.toFixed(1)},${py.toFixed(1)} ${cx.toFixed(1)},${y.toFixed(1)} ${x.toFixed(1)},${y.toFixed(1)}`;
        }
      }
      return d;
    };
    return `${smoothLine(points, false)} ${smoothLine(baselineYs, true)} Z`;
  }

  function renderSegmentedGauge(savingsRate) {
    const segCount = 24;
    const cx = 66, cy = 66, rOut = 58, rIn = 46;
    const hasRate = Number.isFinite(savingsRate);
    const clamped = hasRate ? Math.max(0, Math.min(100, savingsRate)) : 0;
    const litCount = hasRate ? Math.round((clamped / 100) * segCount) : 0;
    const palette = ['#FF5C77', '#FFC93C', '#1CE08A', '#8B6BFF'];
    let ticks = '';
    for (let i = 0; i < segCount; i++) {
      const angle = ((i / segCount) * 300 - 240) * (Math.PI / 180);
      const x1 = cx + Math.cos(angle) * rIn;
      const y1 = cy + Math.sin(angle) * rIn;
      const x2 = cx + Math.cos(angle) * rOut;
      const y2 = cy + Math.sin(angle) * rOut;
      let stroke = 'rgba(255,255,255,0.10)';
      if (i < litCount) {
        const pIdx = Math.min(palette.length - 1, Math.floor((i / segCount) * palette.length));
        stroke = palette[pIdx];
      }
      ticks += `<line x1="${x1.toFixed(1)}" y1="${y1.toFixed(1)}" x2="${x2.toFixed(1)}" y2="${y2.toFixed(1)}" stroke="${stroke}" stroke-width="5" stroke-linecap="round" />`;
    }
    const displayVal = hasRate
      ? `${clamped.toLocaleString('id-ID', { maximumFractionDigits: 0 })}%`
      : '—';
    const subLabel = hasRate ? (savingsRate < 0 ? 'Defisit' : 'Tabungan') : 'N/A';
    return `
      <div class="gauge-wrap">
        <svg viewBox="0 0 132 132" width="132" height="132" aria-label="Rasio tabungan">
          ${ticks}
        </svg>
        <div class="gauge-center">
          <div class="gauge-val tabular">${S.esc(displayVal)}</div>
          <div class="gauge-sub">${S.esc(subLabel)}</div>
        </div>
      </div>
    `;
  }

  function renderStreamRibbonChart(months, activeBar) {
    const W = 540, H = 190, midY = 95, padX = 18;
    const step = (W - padX * 2) / Math.max(1, months.length - 1);
    const xs = months.map((_, i) => padX + i * step);
    const totals = months.map((m) => Math.max(0, m.income) + Math.max(0, m.expense) + Math.max(0, m.savings) + Math.max(0, m.loan));
    const maxHalf = Math.max(500_000, ...totals) / 2;
    const scale = (v) => (Math.max(0, v) / maxHalf) * (midY - 22);

    // Layer order (centered mirror stream like reference image):
    // Upper half: Masuk (mint) + Pinjaman (violet)
    // Lower half: Keluar (coral) + Tabungan (amber)
    const layers = [
      { key: 'income', color: '#1CE08A', vals: months.map((m) => m.income), dir: -1 },
      { key: 'loan', color: '#8B6BFF', vals: months.map((m) => m.loan), dir: -1 },
      { key: 'savings', color: '#FFC93C', vals: months.map((m) => m.savings), dir: 1 },
      { key: 'expense', color: '#FF5C77', vals: months.map((m) => m.expense), dir: 1 }
    ];

    const stackPos = months.map(() => 0);
    const stackNeg = months.map(() => 0);
    const paths = layers.map((ly) => {
      const upper = [];
      const lower = [];
      for (let i = 0; i < months.length; i++) {
        const h = Math.max(4, scale(ly.vals[i])); // slight floor so ribbons stay visually fluid
        if (ly.dir < 0) {
          const base = midY - stackNeg[i];
          const top = base - h;
          upper.push([xs[i], top]);
          lower.push([xs[i], base]);
          stackNeg[i] += h;
        } else {
          const base = midY + stackPos[i];
          const bot = base + h;
          upper.push([xs[i], base]);
          lower.push([xs[i], bot]);
          stackPos[i] += h;
        }
      }
      return `<path d="${buildStreamPath(upper, lower)}" fill="${ly.color}" fill-opacity="0.92"></path>`;
    });

    const activeIdx = Math.max(0, months.findIndex((m) => m.ym === activeBar.ym));
    const ax = xs[activeIdx];
    const barSum = Math.max(1, activeBar.income + activeBar.expense + activeBar.savings + activeBar.loan);
    const pct = (v) => Math.min(100, Math.round((v / barSum) * 100));

    return `
      <div class="stream-svg-box">
        <svg viewBox="0 0 ${W} ${H}" width="100%" height="186" preserveAspectRatio="none" role="img" aria-label="Grafik aliran arus kas 6 bulan">
          <line x1="${padX}" y1="${midY}" x2="${W - padX}" y2="${midY}" stroke="rgba(255,255,255,0.12)" stroke-width="1" />
          ${paths.join('')}
          <line x1="${ax.toFixed(1)}" y1="12" x2="${ax.toFixed(1)}" y2="${H - 12}" stroke="rgba(255,255,255,0.8)" stroke-width="1.5" stroke-dasharray="4 4" />
          <circle cx="${ax.toFixed(1)}" cy="${midY}" r="9" fill="#050507" stroke="#FFFFFF" stroke-width="2.5"></circle>
          <circle cx="${ax.toFixed(1)}" cy="${midY}" r="3.5" fill="#C6F865"></circle>
        </svg>
        <div class="stream-months-row">
          ${months.map((m) => `
            <button class="stream-month-btn ${m.ym === activeBar.ym ? 'active' : ''}" data-chart-month="${S.esc(m.ym)}" type="button">${S.esc(m.label)}</button>
          `).join('')}
        </div>
      </div>
      <div class="stream-legend-bars">
        <div class="stream-legend-item">
          <div class="stream-legend-top"><span><span class="kpi-dot" style="background:var(--pop-mint)"></span> Masuk</span><strong class="tabular">${S.formatRpCompact(activeBar.income)}</strong></div>
          <div class="stream-legend-track"><div class="stream-legend-fill" style="width:${pct(activeBar.income)}%;background:var(--pop-mint)"></div></div>
        </div>
        <div class="stream-legend-item">
          <div class="stream-legend-top"><span><span class="kpi-dot" style="background:var(--pop-coral)"></span> Keluar</span><strong class="tabular">${S.formatRpCompact(activeBar.expense)}</strong></div>
          <div class="stream-legend-track"><div class="stream-legend-fill" style="width:${pct(activeBar.expense)}%;background:var(--pop-coral)"></div></div>
        </div>
        <div class="stream-legend-item">
          <div class="stream-legend-top"><span><span class="kpi-dot" style="background:var(--pop-amber)"></span> Tabungan</span><strong class="tabular">${S.formatRpCompact(activeBar.savings)}</strong></div>
          <div class="stream-legend-track"><div class="stream-legend-fill" style="width:${pct(activeBar.savings)}%;background:var(--pop-amber)"></div></div>
        </div>
        <div class="stream-legend-item">
          <div class="stream-legend-top"><span><span class="kpi-dot" style="background:var(--pop-violet)"></span> Pinjaman</span><strong class="tabular">${S.formatRpCompact(activeBar.loan)}</strong></div>
          <div class="stream-legend-track"><div class="stream-legend-fill" style="width:${pct(activeBar.loan)}%;background:var(--pop-violet)"></div></div>
        </div>
      </div>
    `;
  }

  function renderAnalytics(ctx) {
    const { selectedMonth, selectedChartMonth, chartMode = 'ribbon' } = ctx;
    const st = S.get();
    const nw = S.getNetWorthData();
    const sm = S.getSummaryForMonth(selectedMonth);
    const alerts = S.getUpcomingBillAlerts();
    const findingsCount = nw.negativeLiquidAccounts.length + alerts.length;

    const months = [];
    for (let i = 5; i >= 0; i--) {
      const ym = S.shiftMonth(selectedMonth, -i);
      const s = S.getSummaryForMonth(ym);
      months.push({
        ym,
        label: S.formatMonthShort(ym),
        income: s.income,
        expense: s.expense,
        savings: s.goalDeposits + s.investBuys,
        loan: s.loanInflow || 0,
        debtPrincipalPaid: s.debtPrincipalPaid || 0
      });
    }
    const maxBar = Math.max(1_000_000, ...months.flatMap((m) => [m.income, m.expense]));
    const activeYm = months.some((m) => m.ym === selectedChartMonth) ? selectedChartMonth : selectedMonth;
    const activeBar = months.find((m) => m.ym === activeYm) || months[months.length - 1];

    const catEntries = Object.entries(sm.expenseByCat).sort((a, b) => b[1] - a[1]);
    const headClasses = ['head-coral', 'head-amber', 'head-violet', 'head-mint'];
    const topColorCards = catEntries.length
      ? catEntries.slice(0, 4).map(([cat, amt], idx) => {
          const pct = sm.expense > 0 ? (amt / sm.expense) * 100 : 0;
          return `
            <div class="color-bento-card" data-nav="transactions">
              <div class="color-bento-head ${headClasses[idx % headClasses.length]}">
                <span>${S.esc(cat)}</span>
                <span aria-hidden="true">●</span>
              </div>
              <div class="color-bento-body">
                <strong class="tabular" style="font-size:1.02rem">${S.formatRpCompact(amt)}</strong>
                <div class="small muted tabular">${S.formatPct(pct)} dari belanja</div>
              </div>
            </div>
          `;
        }).join('')
      : `<div class="card muted small" style="grid-column:1/-1">Belum ada pengeluaran pada bulan ini.</div>`;

    const catHtml = catEntries.length
      ? catEntries.map(([cat, amt]) => {
          const pct = sm.expense > 0 ? (amt / sm.expense) * 100 : 0;
          return `
            <div>
              <div class="row-between">
                <strong style="font-size:0.88rem">${S.esc(cat)}</strong>
                <span class="tabular" style="font-size:0.84rem">${S.formatRp(amt)} <span class="muted">(${S.formatPct(pct)})</span></span>
              </div>
              <div class="progress-track"><div class="progress-fill lavender" style="width:${Math.min(100, pct).toFixed(1)}%"></div></div>
            </div>
          `;
        }).join('')
      : '<div class="muted">Belum ada pengeluaran pada bulan ini.</div>';

    const statusBadge = !Number.isFinite(sm.savingsRate)
      ? '<span class="status-pill status-netral">— (N/A)</span>'
      : sm.savingsRate >= 20
        ? '<span class="status-pill status-sehat">● Sehat</span>'
        : sm.savingsRate >= 0
          ? '<span class="status-pill status-waspada">● Waspada</span>'
          : '<span class="status-pill status-kritis">● Defisit</span>';

    // Multi-color goal strip (Goals Achieves style)
    const goalSegColors = ['goal-seg-coral', 'goal-seg-mint', 'goal-seg-amber', 'goal-seg-violet'];
    const goalList = st.goals.slice(0, 4);
    const totalTargetAll = goalList.reduce((s, g) => s + Math.max(0, Number(g.target) || 0), 0);
    const totalSavedAll = goalList.reduce((s, g) => s + Math.max(0, Number(g.saved) || 0), 0);
    const overallGoalPct = totalTargetAll > 0 ? (totalSavedAll / totalTargetAll) * 100 : 0;

    return `
      ${renderMonthBar(selectedMonth)}
      ${renderEmptyMonthBanner(selectedMonth, sm.txs.length)}

      <section class="bento-hero">
        <div class="bento-gauge-card">
          ${renderSegmentedGauge(sm.savingsRate)}
          <div class="min-0" style="display:flex;flex-direction:column;gap:8px;flex:1">
            ${statusBadge}
            <div>
              <div class="muted small">Arus Bersih</div>
              <div class="kpi-value tabular ${sm.surplus >= 0 ? 'text-mint' : 'text-coral'}" style="margin-top:2px">${S.formatRpCompact(sm.surplus)}</div>
            </div>
            <div class="muted small tabular">${sm.txs.length} transaksi</div>
          </div>
        </div>

        <div class="bento-nw-card">
          <div class="row-between">
            <span class="eyebrow">Kekayaan Bersih</span>
            ${findingsCount > 0
              ? `<button class="pop-bell-pill" data-nav="accounts" type="button">${SVG.alert}<span>${findingsCount} Temuan</span></button>`
              : '<span class="status-pill status-sehat">Semua Aman</span>'}
          </div>
          <div class="hero-amount tabular" style="margin:2px 0">${S.formatRp(nw.netWorth)}</div>
          <div class="row-between" style="margin-top:2px">
            <div class="muted small tabular">Aset ${S.formatRpCompact(nw.totalAssets)} • Utang ${S.formatRpCompact(nw.totalDebts)}</div>
            <button class="pop-cta-pill" data-action="open-add" type="button">${SVG.plus}<span>Catat</span></button>
          </div>
        </div>
      </section>

      <section class="grid-4">
        <div class="card" style="padding:14px">
          <div class="row-between"><span class="muted small">Pemasukan</span><span class="kpi-dot" style="background:var(--pop-mint)"></span></div>
          <div class="kpi-value tabular text-mint" style="font-size:1.05rem">${S.formatRpCompact(sm.income)}</div>
        </div>
        <div class="card" style="padding:14px">
          <div class="row-between"><span class="muted small">Pengeluaran</span><span class="kpi-dot" style="background:var(--pop-coral)"></span></div>
          <div class="kpi-value tabular text-coral" style="font-size:1.05rem">${S.formatRpCompact(sm.expense)}</div>
        </div>
        <div class="card" style="padding:14px">
          <div class="row-between"><span class="muted small">Setor Target</span><span class="kpi-dot" style="background:var(--pop-amber)"></span></div>
          <div class="kpi-value tabular text-amber" style="font-size:1.05rem">${S.formatRpCompact(sm.goalDeposits + sm.investBuys)}</div>
        </div>
        <div class="card" style="padding:14px">
          <div class="row-between"><span class="muted small">Pinjaman Masuk</span><span class="kpi-dot" style="background:var(--pop-violet)"></span></div>
          <div class="kpi-value tabular text-violet" style="font-size:1.05rem">${S.formatRpCompact(sm.loanInflow || 0)}</div>
        </div>
      </section>

      <section class="card chart-wrap stream-card">
        <div class="row-between">
          <div>
            <h2 class="section-title" style="margin:0">Analitik Arus 6 Bulan</h2>
            <div class="small muted tabular">Aktif: <strong>${S.esc(S.formatMonthFull(activeBar.ym))}</strong>${activeBar.debtPrincipalPaid > 0 ? ` • Pokok utang dibayar ${S.formatRpCompact(activeBar.debtPrincipalPaid)}` : ''}</div>
          </div>
          <div class="chart-mode-toggle" role="tablist" aria-label="Mode grafik">
            <button class="chart-mode-btn ${chartMode === 'ribbon' ? 'active' : ''}" data-chart-mode="ribbon" type="button">Ribbon</button>
            <button class="chart-mode-btn ${chartMode === 'bars' ? 'active' : ''}" data-chart-mode="bars" type="button">Batang</button>
          </div>
        </div>

        ${chartMode === 'ribbon'
          ? renderStreamRibbonChart(months, activeBar)
          : `
            <div class="chart-tooltip tabular">
              <strong>${S.esc(S.formatMonthFull(activeBar.ym))}</strong>
              <span>
                <span class="text-mint">Masuk ${S.formatRpCompact(activeBar.income)}</span>
                &nbsp;•&nbsp;
                <span class="text-coral">Keluar ${S.formatRpCompact(activeBar.expense)}</span>
                ${activeBar.loan > 0 ? `&nbsp;•&nbsp;<span class="text-violet">Pinjaman ${S.formatRpCompact(activeBar.loan)}</span>` : ''}
              </span>
            </div>
            <div class="chart-body">
              <div class="chart-yaxis tabular">
                <span>${S.formatRpCompact(maxBar)}</span>
                <span>${S.formatRpCompact(maxBar / 2)}</span>
                <span>${S.isPrivate() ? 'Rp•••' : 'Rp0'}</span>
              </div>
              <div class="chart-bars">
                ${months.map((m) => {
                  const inH = Math.max(3, Math.round((m.income / maxBar) * 156));
                  const outH = Math.max(3, Math.round((m.expense / maxBar) * 156));
                  const sel = m.ym === activeBar.ym ? 'selected' : '';
                  return `
                    <button class="bar-col ${sel}" data-chart-month="${S.esc(m.ym)}" type="button" aria-label="Pilih ${S.esc(S.formatMonthFull(m.ym))}">
                      <div class="bar-pair">
                        <div class="bar bar-in" style="height:${inH}px"></div>
                        <div class="bar bar-out" style="height:${outH}px"></div>
                      </div>
                      <span class="bar-label">${S.esc(m.label)}</span>
                    </button>
                  `;
                }).join('')}
              </div>
            </div>
          `}
      </section>

      <section style="display:flex;flex-direction:column;gap:10px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Kategori Belanja Terbesar</h2>
          <button class="btn btn-surface btn-xs" data-nav="transactions" type="button">Riwayat</button>
        </div>
        <div class="color-card-strip">${topColorCards}</div>
      </section>

      ${goalList.length ? `
        <section class="card card-clickable" data-nav="savings" style="display:flex;flex-direction:column;gap:10px">
          <div class="row-between">
            <h2 class="section-title" style="margin:0">Progres Target &amp; Pos</h2>
            <span class="status-pill ${overallGoalPct >= 100 ? 'status-sehat' : 'status-waspada'} tabular">${S.formatPct(overallGoalPct)} Tercapai</span>
          </div>
          <div class="goal-multi-bar">
            ${goalList.map((g, i) => {
              const weight = totalTargetAll > 0 ? Math.max(12, Math.round((Math.max(1, g.target) / totalTargetAll) * 100)) : 25;
              const pctG = g.target > 0 ? Math.min(100, Math.round((g.saved / g.target) * 100)) : 0;
              return `<div class="goal-seg-pill ${goalSegColors[i % goalSegColors.length]}" style="width:${weight}%" title="${S.esc(g.name)} (${pctG}%)">${S.esc(g.name.split(' ')[0])} ${pctG}%</div>`;
            }).join('')}
          </div>
          <div class="row-between small muted tabular">
            <span>Terkumpul ${S.formatRpCompact(totalSavedAll)} dari ${S.formatRpCompact(totalTargetAll)}</span>
            <span>Lihat semua →</span>
          </div>
        </section>
      ` : ''}

      ${renderFindingsPanel(nw)}

      <section class="card">
        <div class="row-between" style="margin-bottom:10px">
          <h2 class="section-title" style="margin:0">Rincian Pengeluaran per Kategori</h2>
          <button class="btn btn-surface btn-xs" data-nav="cashflow" type="button">Arus Kas</button>
        </div>
        <div class="list" style="gap:10px">${catHtml}</div>
      </section>
    `;
  }

  function renderTransactions(ctx) {
    const { selectedMonth, txFilterType, txSearch } = ctx;
    const st = S.get();
    const sm = S.getSummaryForMonth(selectedMonth);
    const q = String(txSearch || '').trim().toLowerCase();
    const accMap = Object.fromEntries(st.accounts.map((a) => [a.id, a.name]));
    const goalMap = Object.fromEntries(st.goals.map((g) => [g.id, g.name]));
    const debtMap = Object.fromEntries(st.debts.map((d) => [d.id, d.name]));

    const filtered = sm.txs.filter((t) => {
      if (txFilterType !== 'ALL' && t.type !== txFilterType) return false;
      if (q && !`${t.note || ''} ${t.category || ''} ${accMap[t.accountId] || ''} ${debtMap[t.debtId] || ''} ${goalMap[t.goalId] || ''}`.toLowerCase().includes(q)) return false;
      return true;
    }).sort((a, b) => b.date.localeCompare(a.date));

    const groups = {};
    filtered.forEach((t) => {
      (groups[t.date] ||= []).push(t);
    });

    const listHtml = Object.keys(groups).length
      ? Object.entries(groups).map(([date, items]) => `
          <div class="date-group-header">${S.esc(S.formatDateId(date))}</div>
          <div class="list">
            ${items.map((t) => {
              let badge = `<div class="kpi-badge badge-soft">${SVG.swap}</div>`;
              let sign = '';
              let amtCls = '';
              let routeLabel = accMap[t.accountId] || 'Akun';
              if (t.type === 'INCOME') {
                badge = `<div class="kpi-badge badge-mint">${SVG.downLeft}</div>`;
                sign = '+'; amtCls = 'text-mint';
              } else if (t.type === 'EXPENSE') {
                badge = `<div class="kpi-badge badge-coral">${SVG.upRight}</div>`;
                sign = '-'; amtCls = 'text-coral';
              } else if (t.type === 'LOAN_DISBURSEMENT') {
                badge = `<div class="kpi-badge badge-violet">${SVG.wallet}</div>`;
                sign = '+'; amtCls = 'text-violet';
                routeLabel = `${debtMap[t.debtId] || 'Utang'} → ${accMap[t.accountId] || 'Akun'}`;
              } else if (t.type === 'TRANSFER') {
                routeLabel = `${accMap[t.accountId] || 'Akun'} → ${accMap[t.toAccountId] || 'Akun'}`;
              } else if (t.type === 'GOAL_DEPOSIT') {
                badge = `<div class="kpi-badge badge-amber">${SVG.target}</div>`;
                routeLabel = `${accMap[t.accountId] || 'Akun'} → ${goalMap[t.goalId] || 'Target'}`;
              } else if (t.type === 'GOAL_WITHDRAW') {
                if (t.isConsumeOutflow) {
                  badge = `<div class="kpi-badge badge-coral">${SVG.target}</div>`;
                  sign = '-'; amtCls = 'text-coral';
                  routeLabel = `${goalMap[t.goalId] || 'Target'} → Konsumsi (Bukan Aset)`;
                } else if (t.isCapitalizeOutflow) {
                  badge = `<div class="kpi-badge badge-soft">${SVG.target}</div>`;
                  routeLabel = `${goalMap[t.goalId] || 'Target'} → Aset Tetap`;
                } else {
                  badge = `<div class="kpi-badge badge-amber">${SVG.target}</div>`;
                  routeLabel = `${goalMap[t.goalId] || 'Target'} → ${accMap[t.toAccountId] || 'Akun'}`;
                }
              } else if (t.type === 'INVEST_TRADE') {
                badge = `<div class="kpi-badge badge-soft">${SVG.pie}</div>`;
                sign = t.tradeDirection === 'SELL' ? '+' : '-';
                routeLabel = `${t.tradeDirection === 'SELL' ? 'Jual' : 'Beli'} • ${accMap[t.accountId] || 'RDN'}`;
              } else if (t.type === 'DEBT_PAYMENT') {
                badge = `<div class="kpi-badge badge-violet">${SVG.scale}</div>`;
                sign = '-'; amtCls = 'text-violet';
                routeLabel = `${accMap[t.accountId] || 'Akun'} → ${debtMap[t.debtId] || accMap[t.toAccountId] || 'Utang'}`;
              } else if (t.type === 'RECEIVABLE') {
                badge = `<div class="kpi-badge badge-amber">${SVG.swap}</div>`;
                routeLabel = `${t.receivableDirection === 'COLLECT' ? 'Terima' : 'Talangan'} • ${accMap[t.accountId] || 'Akun'}`;
              }

              const metaLabel = S.TX_TYPE_META[t.type]?.short || t.type;
              return `
                <div class="list-item">
                  <div class="list-item-left">
                    ${badge}
                    <div class="list-item-meta">
                      <div class="list-item-title">${S.esc(t.note || t.category || metaLabel)}</div>
                      <div class="list-item-sub">${S.esc(t.category || metaLabel)} • ${S.esc(routeLabel)}${t.recurringKey ? ' • Rutin' : ''}</div>
                    </div>
                  </div>
                  <div class="row-gap" style="gap:2px;flex-wrap:nowrap">
                    <div class="list-item-right tabular">
                      <strong class="${amtCls}">${sign}${S.formatRp(t.amount)}</strong>
                      ${t.feeAmount ? `<div class="small muted">Bunga ${S.formatRp(t.feeAmount)}</div>` : ''}
                    </div>
                    <button class="tx-action-btn" data-edit-tx="${S.esc(t.id)}" aria-label="Edit transaksi" title="Edit transaksi" type="button">${SVG.edit}</button>
                    <button class="del-btn" data-del-tx="${S.esc(t.id)}" aria-label="Hapus transaksi" title="Hapus transaksi" type="button">${SVG.trash}</button>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        `).join('')
      : `<div class="card empty-state">
          <div>Belum ada transaksi yang cocok di ${S.esc(S.formatMonthFull(selectedMonth))}.</div>
          <button class="btn btn-lime btn-sm" data-action="open-add" type="button">${SVG.plus} Tambah Transaksi</button>
        </div>`;

    return `
      ${renderMonthBar(selectedMonth)}
      ${renderEmptyMonthBanner(selectedMonth, sm.txs.length)}
      <div class="field">
        <input class="input" id="txSearchInput" type="search" placeholder="Cari catatan, kategori, atau rekening..." value="${S.esc(txSearch)}" />
      </div>
      <div class="chips">
        ${[
          ['ALL', 'Semua'],
          ['INCOME', 'Pemasukan'],
          ['EXPENSE', 'Pengeluaran'],
          ['LOAN_DISBURSEMENT', 'Pinjaman'],
          ['TRANSFER', 'Mutasi'],
          ['GOAL_DEPOSIT', 'Setor Target'],
          ['GOAL_WITHDRAW', 'Realisasi/Tarik'],
          ['INVEST_TRADE', 'Investasi'],
          ['DEBT_PAYMENT', 'Bayar Utang'],
          ['RECEIVABLE', 'Piutang']
        ].map(([k, lbl]) => `<button class="chip ${txFilterType === k ? 'active' : ''}" data-tx-filter="${k}" type="button">${lbl}</button>`).join('')}
      </div>
      ${listHtml}
    `;
  }

  function renderAccounts(ctx) {
    const showInactive = !!ctx.showInactiveAccounts;
    const nw = S.getNetWorthData();

    const groupsOrder = ['CASH', 'BANK', 'EWALLET', 'RDN', 'LIABILITY_CARD'];
    const sectionHtml = groupsOrder.map((gKey) => {
      const meta = S.ACCOUNT_GROUP_META[gKey];
      const rows = nw.accountRows.filter((a) => a.group === gKey && (showInactive || a.active));
      const totalGroup = nw.accountRows.filter((a) => a.group === gKey).reduce((s, a) => s + a.balance, 0);

      const cards = rows.length
        ? rows.map((a) => {
            const negWarn = !meta.isLiability && a.balance < 0;
            return `
              <div class="card card-clickable" data-open-ledger="${S.esc(a.id)}">
                <div class="row-between">
                  <strong style="font-size:0.95rem">${S.esc(a.name)}${!a.active ? ' <span class="muted small">(Nonaktif)</span>' : ''}</strong>
                  <span class="status-pill ${negWarn ? 'status-kritis' : (meta.isLiability && a.balance > 0 ? 'status-waspada' : 'status-netral')}">${S.esc(meta.short)}</span>
                </div>
                <div class="kpi-value tabular ${negWarn ? 'text-coral' : (meta.isLiability && a.balance > 0 ? 'text-coral' : '')}">${S.formatRp(a.balance)}</div>
                ${!meta.isLiability && a.allocated > 0
                  ? `<div class="muted small tabular" style="margin-top:4px">Bebas: <strong>${S.formatRp(a.free)}</strong> • Dialokasikan: ${S.formatRp(a.allocated)}</div>`
                  : `<div class="muted small" style="margin-top:4px">Klik untuk lihat buku besar saldo berjalan</div>`}
                <div class="row-gap" style="margin-top:10px" onclick="event.stopPropagation()">
                  <button class="btn btn-surface btn-xs" data-edit-account="${S.esc(a.id)}" type="button">${SVG.edit} Edit</button>
                  ${negWarn ? `<button class="btn btn-lime btn-xs" data-quick-topup="${S.esc(a.id)}" type="button">+ Top-Up</button>` : ''}
                </div>
              </div>
            `;
          }).join('')
        : `<div class="card muted small">Belum ada akun aktif pada kelompok ${S.esc(meta.label)}.</div>`;

      return `
        <div class="row-between" style="margin-top:6px">
          <h2 class="section-title" style="margin:0">${S.esc(meta.label)}</h2>
          <span class="tabular ${meta.isLiability && totalGroup > 0 ? 'text-coral' : 'text-lime'}" style="font-weight:700;font-size:0.9rem">${S.formatRp(totalGroup)}</span>
        </div>
        <div class="grid-2">${cards}</div>
      `;
    }).join('');

    const negAlerts = nw.negativeLiquidAccounts.map((acc) => `
      <div class="banner-danger">
        <span>Saldo <strong>${S.esc(acc.name)}</strong> minus (${S.formatRp(acc.balance)}). Hindari saldo minus pada kas/bank/e-wallet.</span>
        <div class="row-gap">
          <button class="btn btn-lime btn-xs" data-quick-topup="${S.esc(acc.id)}" type="button">+ Catat Top-Up</button>
          <button class="btn btn-surface btn-xs" data-fix-paylater="${S.esc(acc.id)}" type="button">Ubah ke PayLater</button>
        </div>
      </div>
    `).join('');

    return `
      <section class="card card-hero">
        <div class="row-between">
          <div>
            <div class="eyebrow">Total Likuid (Kas + Bank + E-Wallet)</div>
            <div class="hero-amount tabular">${S.formatRp(nw.liquidAssets)}</div>
          </div>
          <div class="row-gap">
            <button class="btn btn-lime btn-sm" data-action="open-add-account" type="button">${SVG.plus} Akun Baru</button>
          </div>
        </div>
        <div class="grid-4" style="margin-top:10px">
          <div><div class="muted small">Kas</div><strong class="tabular">${S.formatRpCompact(nw.cash)}</strong></div>
          <div><div class="muted small">Bank</div><strong class="tabular">${S.formatRpCompact(nw.bank)}</strong></div>
          <div><div class="muted small">RDN</div><strong class="tabular">${S.formatRpCompact(nw.rdn)}</strong></div>
          <div><div class="muted small">Tabungan</div><strong class="tabular text-lime">${S.formatRpCompact(nw.allocatedSavingsTotal)}</strong></div>
        </div>
      </section>

      ${negAlerts}

      <div class="row-between">
        <span class="muted small">Rumus otomatis: Saldo Akhir = Saldo Awal + Masuk − Keluar ± Mutasi</span>
        <label class="toggle-row" style="padding:6px 12px;border-radius:999px">
          <span class="small">Tampilkan nonaktif</span>
          <input type="checkbox" id="toggleInactiveAccounts" ${showInactive ? 'checked' : ''} />
        </label>
      </div>

      ${sectionHtml}
    `;
  }

  function renderSavings() {
    const st = S.get();
    const nw = S.getNetWorthData();
    const accMap = Object.fromEntries(st.accounts.map((a) => [a.id, a.name]));

    const renderGroup = (title, kind, emptyMsg) => {
      const items = st.goals.filter((g) => g.kind === kind && g.status !== 'REALIZED');
      const cards = items.length
        ? items.map((g) => {
            const pct = g.target > 0 ? Math.min(100, (g.saved / g.target) * 100) : 0;
            const storageAcc = accMap[g.storageAccountId] || 'Belum dipilih';
            return `
              <div class="card">
                <div class="row-between">
                  <div class="min-0">
                    <strong style="font-size:0.95rem">${S.esc(g.name)}</strong>
                    <div class="muted small tabular">${S.formatRp(g.saved)} dari ${S.formatRp(g.target)} • Simpan di <strong>${S.esc(storageAcc)}</strong></div>
                  </div>
                  <span class="status-pill ${pct >= 100 ? 'status-sehat' : 'status-waspada'} tabular">${S.formatPct(pct)}</span>
                </div>
                <div class="progress-track"><div class="progress-fill ${pct >= 100 ? '' : 'lavender'}" style="width:${pct.toFixed(1)}%"></div></div>
                <div class="row-gap" style="margin-top:10px">
                  <button class="btn btn-lime btn-xs" data-topup-goal="${S.esc(g.id)}" type="button">${SVG.plus} Setor</button>
                  <button class="btn btn-surface btn-xs" data-realize-goal="${S.esc(g.id)}" type="button">Realisasi</button>
                  <button class="btn btn-danger btn-xs" data-del-goal="${S.esc(g.id)}" type="button">Hapus</button>
                </div>
              </div>
            `;
          }).join('')
        : `<div class="card muted small">${S.esc(emptyMsg)}</div>`;
      return `
        <h2 class="section-title" style="margin-top:6px">${S.esc(title)}</h2>
        <div class="grid-2">${cards}</div>
      `;
    };

    const realized = st.goals.filter((g) => g.status === 'REALIZED');
    const storageRows = nw.accountRows.filter((a) => a.allocated > 0);

    return `
      <section class="grid-3">
        <div class="card">
          <div class="muted">Dialokasikan ke Target</div>
          <div class="kpi-value tabular text-lime">${S.formatRp(nw.allocatedSavingsTotal)}</div>
        </div>
        <div class="card">
          <div class="muted">Piutang / Talangan</div>
          <div class="kpi-value tabular text-amber">${S.formatRp(nw.receivablesTotal)}</div>
        </div>
        <div class="card">
          <div class="muted">Aset Tetap (Hasil Kapitalisasi)</div>
          <div class="kpi-value tabular">${S.formatRp(nw.fixedAssetsTotal)}</div>
        </div>
      </section>

      <div class="row-between">
        <span class="muted small">Saldo bank tetap cocok; UI memisahkan <strong>Saldo Bebas Pakai</strong> vs <strong>Dialokasikan</strong>.</span>
        <button class="btn btn-lime btn-sm" data-action="open-add-goal" type="button">${SVG.plus} Pos Baru</button>
      </div>

      ${storageRows.length ? `
        <section class="card">
          <h2 class="section-title" style="margin:0 0 8px">Rincian Rekening Penyimpanan</h2>
          <div class="list">
            ${storageRows.map((a) => `
              <div class="list-item">
                <div>
                  <strong>${S.esc(a.name)}</strong>
                  <div class="list-item-sub tabular">Total Bank: ${S.formatRp(a.balance)} • Dialokasikan: ${S.formatRp(a.allocated)}</div>
                </div>
                <div class="list-item-right tabular">
                  <div class="small muted">Bebas Pakai</div>
                  <strong class="${a.free < 0 ? 'text-coral' : 'text-lime'}">${S.formatRp(a.free)}</strong>
                </div>
              </div>
            `).join('')}
          </div>
        </section>
      ` : ''}

      ${renderGroup('Dana Darurat (3–6× Lajang / 6–12× Berkeluarga)', 'EMERGENCY', 'Belum ada pos Dana Darurat.')}
      ${renderGroup('Target / Sinking Fund', 'SINKING_TARGET', 'Belum ada target tabungan.')}
      ${renderGroup('Pos Lainnya / Piutang', 'OTHER_RECEIVABLE', 'Tidak ada piutang / talangan aktif.')}

      ${realized.length ? `
        <h2 class="section-title">Sudah Direalisasikan (${realized.length})</h2>
        <div class="list">
          ${realized.map((g) => `
            <div class="list-item">
              <div>
                <strong>${S.esc(g.name)}</strong>
                <div class="list-item-sub">Mode: ${g.realizeMode === 'CAPITALIZE' ? 'Kapitalisasi ke Aset Tetap' : 'Konsumsi'}</div>
              </div>
              <strong class="tabular">${S.formatRp(g.saved)}</strong>
            </div>
          `).join('')}
        </div>
      ` : ''}
    `;
  }

  window.NeracaKuViewsCore = {
    SVG,
    renderMonthBar,
    renderEmptyMonthBanner,
    renderAnalytics,
    renderTransactions,
    renderAccounts,
    renderSavings
  };
})();
