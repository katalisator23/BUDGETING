// NeracaKu v4 — Extended Views: Portofolio Multi-Instrumen, Alokasi, Arus Kas, Neraca, Rasio, Rutin & Tahunan, Setelan
(() => {
  'use strict';
  const S = window.NeracaKuState;
  const { SVG, renderMonthBar, renderEmptyMonthBanner } = window.NeracaKuViewsCore;

  function renderPortfolio(ctx) {
    const pf = S.getPortfolioSummary();
    const nw = S.getNetWorthData();
    const classes = Object.keys(S.INSTRUMENT_META);
    const activeSlice = ctx.selectedDonutClass || null;

    // Donut SVG calculations
    const radius = 68;
    const circumference = 2 * Math.PI * radius;
    let offset = 0;
    const segments = classes.map((k) => {
      const val = pf.byClass[k] || 0;
      const pct = pf.totalMarket > 0 ? (val / pf.totalMarket) * 100 : 0;
      const dash = (pct / 100) * circumference;
      const seg = { key: k, label: S.INSTRUMENT_META[k].label, color: S.INSTRUMENT_META[k].color, val, pct, dash, offset };
      offset += dash;
      return seg;
    }).filter((s) => s.val > 0);

    const focused = activeSlice ? segments.find((s) => s.key === activeSlice) : null;

    const targetByClass = {};
    classes.forEach((k) => { targetByClass[k] = 0; });
    pf.rows.forEach((r) => {
      const k = S.INSTRUMENT_META[r.instrument] ? r.instrument : 'KRIPTO_LAINNYA';
      targetByClass[k] += Number(r.targetWeightPct) || 0;
    });

    return `
      <section class="grid-4">
        <div class="card">
          <div class="muted small">Total Modal</div>
          <div class="kpi-value tabular">${S.formatRpCompact(pf.totalCost)}</div>
        </div>
        <div class="card">
          <div class="muted small">Nilai Pasar Aset</div>
          <div class="kpi-value tabular text-lime">${S.formatRpCompact(pf.totalMarket)}</div>
        </div>
        <div class="card">
          <div class="muted small">Untung / Rugi</div>
          <div class="kpi-value tabular ${pf.gain >= 0 ? 'text-lime' : 'text-coral'}">${pf.gain >= 0 ? '+' : ''}${S.formatRpCompact(pf.gain)}</div>
          <div class="small muted tabular">${S.formatPct(pf.gainPct)}</div>
        </div>
        <div class="card">
          <div class="muted small">Passive Income / thn</div>
          <div class="kpi-value tabular text-lime">${S.formatRpCompact(pf.totalPassiveAnnual)}</div>
          <div class="small muted tabular">≈ ${S.formatRpCompact(Math.round(pf.totalPassiveAnnual / 12))}/bln</div>
        </div>
      </section>

      <section class="card">
        <div class="row-between">
          <div>
            <h2 class="section-title" style="margin:0">Bobot Alokasi vs Target Rebalancing</h2>
            <p class="muted small" style="margin:2px 0 0">Kas RDN (${S.formatRp(nw.rdn)}) dipisahkan dari nilai pasar portofolio.</p>
          </div>
          <button class="btn btn-lime btn-sm" data-action="open-add-investment" type="button">${SVG.plus} Aset Baru</button>
        </div>
        <div class="donut-layout" style="margin-top:14px">
          <div class="donut-svg-wrap">
            <svg viewBox="0 0 180 180" width="188" height="188">
              <circle cx="90" cy="90" r="${radius}" fill="none" stroke="var(--surface-2)" stroke-width="24"></circle>
              ${segments.map((s) => `
                <circle class="donut-seg" data-donut-class="${s.key}" cx="90" cy="90" r="${radius}" fill="none"
                  stroke="${s.color}" stroke-width="${activeSlice === s.key ? 30 : 24}"
                  stroke-dasharray="${s.dash.toFixed(2)} ${circumference.toFixed(2)}"
                  stroke-dashoffset="${(-s.offset).toFixed(2)}"
                  transform="rotate(-90 90 90)" opacity="${activeSlice && activeSlice !== s.key ? 0.45 : 1}"></circle>
              `).join('')}
            </svg>
            <div class="donut-center">
              <div class="muted small">${focused ? S.esc(focused.label.split(' ')[0]) : 'Total'}</div>
              <strong class="tabular" style="font-size:0.95rem">${focused ? S.formatPct(focused.pct) : S.formatRpCompact(pf.totalMarket)}</strong>
              ${focused ? `<div class="small muted tabular">${S.formatRpCompact(focused.val)}</div>` : ''}
            </div>
          </div>
          <div class="legend-list">
            ${classes.map((k) => {
              const val = pf.byClass[k] || 0;
              const pct = pf.totalMarket > 0 ? (val / pf.totalMarket) * 100 : 0;
              const tgt = targetByClass[k] || 0;
              if (val === 0 && tgt === 0) return '';
              return `
                <button class="legend-row ${activeSlice === k ? 'active' : ''}" data-donut-class="${k}" type="button">
                  <div class="row-gap" style="flex-wrap:nowrap">
                    <span class="legend-dot" style="background:${S.INSTRUMENT_META[k].color}"></span>
                    <strong>${S.esc(S.INSTRUMENT_META[k].label)}</strong>
                  </div>
                  <div class="tabular" style="text-align:right">
                    <strong>${S.formatPct(pct)}</strong> <span class="muted small">(Target ${tgt}%)</span>
                  </div>
                </button>
              `;
            }).join('') || '<div class="muted small">Tambahkan instrumen untuk melihat grafik alokasi.</div>'}
          </div>
        </div>
      </section>

      <h2 class="section-title">Daftar Instrumen (${pf.rows.length})</h2>
      <div class="grid-2">
        ${pf.rows.length ? pf.rows.map((inv) => {
          const meta = S.INSTRUMENT_META[inv.instrument] || S.INSTRUMENT_META.KRIPTO_LAINNYA;
          const details = (() => {
            if (inv.instrument === 'REKSADANA') return `${Number(inv.units || 0).toLocaleString('id-ID')} unit • NAB ${S.formatRp(inv.currentPrice)}`;
            if (inv.instrument === 'OBLIGASI') return `${inv.subType || 'SBN'} • Kupon ${inv.couponRatePct}%${inv.taxEnabled ? ' (Pajak 10%)' : ''} • JT ${S.formatDateShortId(inv.maturityDate)}`;
            if (inv.instrument === 'SAHAM') return `${inv.ticker || ''} • ${inv.qty} ${inv.isLot ? 'lot' : 'lbr'} (${inv.currency || 'IDR'})`;
            if (inv.instrument === 'DEPOSITO') return `Bunga ${inv.ratePct}%/thn • ${inv.tenorMonths} bln${inv.taxEnabled ? ' (Pajak 20%)' : ''}`;
            if (inv.instrument === 'EMAS') return `${Number(inv.grams || 0).toLocaleString('id-ID')} gr • Buyback ${S.formatRp(inv.buybackPricePerGram)}/gr`;
            return `${inv.subType || 'Aset Lainnya'} • Kuantitas ${inv.qty || 1}`;
          })();
          return `
            <div class="card">
              <div class="row-between">
                <div class="min-0">
                  <span class="status-pill status-netral">${S.esc(meta.label)}</span>
                  <div style="font-weight:800;font-size:0.98rem;margin-top:6px">${S.esc(inv.name)}</div>
                  <div class="muted small">${S.esc(inv.platform || '')} • ${S.esc(details)}</div>
                </div>
              </div>
              <div class="row-between" style="margin-top:12px">
                <div>
                  <div class="small muted">Nilai Pasar</div>
                  <strong class="tabular" style="font-size:1.08rem">${S.formatRp(inv.market)}</strong>
                </div>
                <div style="text-align:right">
                  <div class="small muted">Untung / Rugi</div>
                  <strong class="tabular ${inv.gain >= 0 ? 'text-lime' : 'text-coral'}">${inv.gain >= 0 ? '+' : ''}${S.formatRp(inv.gain)} (${S.formatPct(inv.gainPct)})</strong>
                </div>
              </div>
              ${inv.annualPassive > 0 ? `<div class="muted small tabular" style="margin-top:6px">Est. passive income: <strong class="text-lime">${S.formatRp(inv.annualPassive)}/thn</strong></div>` : ''}
              <div class="row-gap" style="margin-top:10px">
                <button class="btn btn-surface btn-xs" data-edit-inv="${S.esc(inv.id)}" type="button">${SVG.edit} Edit</button>
                <button class="btn btn-danger btn-xs" data-del-inv="${S.esc(inv.id)}" type="button">${SVG.trash} Hapus</button>
              </div>
            </div>
          `;
        }).join('') : '<div class="card empty-state">Belum ada aset investasi tercatat.</div>'}
      </div>
    `;
  }

  function renderPeriodToggle(periodMode) {
    const mode = periodMode === 'year' ? 'year' : 'month';
    return `
      <div class="period-toggle" role="tablist" aria-label="Pilih periode laporan">
        <button class="period-btn ${mode === 'month' ? 'active' : ''}" data-period-mode="month" type="button" role="tab" aria-selected="${mode === 'month'}">Bulanan</button>
        <button class="period-btn ${mode === 'year' ? 'active' : ''}" data-period-mode="year" type="button" role="tab" aria-selected="${mode === 'year'}">Tahunan (12 Bulan)</button>
      </div>
    `;
  }

  function renderYearBar(year, activeMonthCount) {
    const y = String(year || S.currentMonthKey().slice(0, 4)).slice(0, 4);
    return `
      <div class="month-bar">
        <button class="icon-btn" data-year-shift="-1" aria-label="Tahun sebelumnya" type="button">${SVG.chevronLeft}</button>
        <div class="month-pill" style="cursor:default">
          ${SVG.calendar}
          <span>Tahun ${S.esc(y)}</span>
          <span class="status-pill status-netral" style="margin-left:4px;padding:2px 8px;font-size:0.7rem">${activeMonthCount}/12 bln aktif</span>
        </div>
        <button class="icon-btn" data-year-shift="1" aria-label="Tahun berikutnya" type="button">${SVG.chevronRight}</button>
      </div>
    `;
  }

  function renderYearComparisonChart(months, opts = {}) {
    const mode = opts.mode || 'cashflow'; // 'cashflow' | 'allocation'
    const budgetMonthly = Math.max(0, Number(opts.budgetMonthly) || 0);
    const maxRaw = Math.max(
      1,
      budgetMonthly,
      ...months.map((m) => mode === 'allocation' ? (m.expense + m.goalDeposits + m.investBuys) : Math.max(m.income, m.expense))
    );
    const yTicks = [maxRaw, Math.round(maxRaw / 2), 0];

    return `
      <div class="year-chart-wrap">
        <div class="year-y-axis tabular">
          ${yTicks.map((v) => `<span>${S.formatRpCompact(v)}</span>`).join('')}
        </div>
        <div class="year-bars-scroll">
          <div class="year-bars-grid">
            ${months.map((m) => {
              const aVal = mode === 'allocation' ? (m.expense + m.goalDeposits + m.investBuys) : m.income;
              const bVal = mode === 'allocation' ? budgetMonthly : m.expense;
              const aPct = Math.max(aVal > 0 ? 4 : 0, Math.round((aVal / maxRaw) * 100));
              const bPct = Math.max(bVal > 0 ? 4 : 0, Math.round((bVal / maxRaw) * 100));
              const tip = mode === 'allocation'
                ? `${m.label}: Realisasi ${S.formatRpRaw(aVal)} / Target ${S.formatRpRaw(bVal)}`
                : `${m.label}: Masuk ${S.formatRpRaw(aVal)} | Keluar ${S.formatRpRaw(bVal)}`;
              return `
                <button class="year-bar-col ${m.txCount === 0 ? 'empty' : ''}" data-jump-month="${S.esc(m.ym)}" title="${S.esc(tip)}" aria-label="${S.esc(tip)}" type="button">
                  <div class="year-bar-pair">
                    <span class="year-bar ${mode === 'allocation' ? 'bar-violet' : 'bar-mint'}" style="height:${aPct}%"></span>
                    <span class="year-bar ${mode === 'allocation' ? 'bar-amber' : 'bar-coral'}" style="height:${bPct}%"></span>
                  </div>
                  <span class="year-bar-lbl">${S.esc(m.label)}</span>
                </button>
              `;
            }).join('')}
          </div>
        </div>
      </div>
      <div class="row-gap small muted" style="margin-top:8px">
        <span><span class="kpi-dot" style="background:var(${mode === 'allocation' ? '--pop-violet' : '--pop-mint'})"></span> ${mode === 'allocation' ? 'Realisasi (Belanja + Tabungan/Inv)' : 'Arus Masuk'}</span>
        <span><span class="kpi-dot" style="background:var(${mode === 'allocation' ? '--pop-amber' : '--pop-coral'})"></span> ${mode === 'allocation' ? 'Target Anggaran / bln' : 'Arus Keluar'}</span>
        <span style="margin-left:auto">Ketuk bulan untuk buka detail</span>
      </div>
    `;
  }

  function renderYearlyAllocation(selectedYear) {
    const st = S.get();
    const cfg = st.budgetConfig;
    const yr = S.getSummaryForYear(selectedYear);
    const annualReserveMonthly = S.getMonthlyAnnualReserve();
    const annualBillsTotal = annualReserveMonthly * 12;

    const groupsMeta = [
      { key: 'TETAP', label: 'Kebutuhan Tetap', color: 'var(--pop-violet)' },
      { key: 'VARIABEL', label: 'Kebutuhan Variabel', color: 'var(--pop-amber)' },
      { key: 'DISKRESIONER', label: 'Diskresioner / Gaya Hidup', color: 'var(--pop-coral)' },
      { key: 'TABUNGAN', label: 'Tabungan & Investasi', color: 'var(--pop-mint)' },
      { key: 'CADANGAN', label: 'Dana Cadangan', color: 'var(--accent)' }
    ];

    const annualBasisIncome = cfg.basis === 'FIXED_TARGET'
      ? Math.round((Number(cfg.fixedTargetIncome) || 0) * 12)
      : yr.income;
    const monthlyBasisRef = cfg.basis === 'FIXED_TARGET'
      ? Math.round(Number(cfg.fixedTargetIncome) || 0)
      : yr.avgIncome;

    const yearlyBudgetFor = (key) => {
      const val = Number(cfg.allocations[key]) || 0;
      return cfg.unit === 'RP' ? Math.round(val * 12) : Math.round((annualBasisIncome * val) / 100);
    };
    const totalMonthlyTarget = groupsMeta.reduce((s, g) => s + Math.round(yearlyBudgetFor(g.key) / 12), 0);

    const yearlyActuals = {
      TETAP: yr.expenseByBucket.TETAP + annualBillsTotal,
      VARIABEL: yr.expenseByBucket.VARIABEL,
      DISKRESIONER: yr.expenseByBucket.DISKRESIONER,
      TABUNGAN: yr.goalDeposits + yr.investBuys,
      CADANGAN: 0
    };

    return `
      ${renderPeriodToggle('year')}
      ${renderYearBar(yr.year, yr.activeMonthCount)}

      <section class="grid-4">
        <div class="card">
          <div class="muted small">Total Pendapatan</div>
          <div class="kpi-value tabular text-mint">${S.formatRpCompact(yr.income)}</div>
          <div class="small muted tabular">Rata2 ${yr.activeMonthCount ? S.formatRpCompact(yr.avgIncome) + '/bln' : '—'}</div>
        </div>
        <div class="card">
          <div class="muted small">Total Pengeluaran</div>
          <div class="kpi-value tabular text-coral">${S.formatRpCompact(yr.expense)}</div>
          <div class="small muted tabular">Rata2 ${yr.activeMonthCount ? S.formatRpCompact(yr.avgExpense) + '/bln' : '—'}</div>
        </div>
        <div class="card">
          <div class="muted small">Setor Target &amp; Inv.</div>
          <div class="kpi-value tabular text-violet">${S.formatRpCompact(yearlyActuals.TABUNGAN)}</div>
          <div class="small muted tabular">Rata2 ${yr.activeMonthCount ? S.formatRpCompact(Math.round(yearlyActuals.TABUNGAN / yr.activeMonthCount)) + '/bln' : '—'}</div>
        </div>
        <div class="card">
          <div class="muted small">Surplus Bersih</div>
          <div class="kpi-value tabular ${yr.surplus >= 0 ? 'text-mint' : 'text-coral'}">${S.formatRpCompact(yr.surplus)}</div>
          <div class="small muted tabular">${Number.isFinite(yr.savingsRate) ? S.formatPct(yr.savingsRate) + ' dari pemasukan' : '— (N/A)'}</div>
        </div>
      </section>

      <section class="card">
        <div class="row-between" style="margin-bottom:10px">
          <div>
            <h2 class="section-title" style="margin:0">Realisasi vs Target Tahunan (${S.esc(yr.year)})</h2>
            <div class="muted small">Basis: ${cfg.basis === 'FIXED_TARGET' ? 'Target Pendapatan Tetap × 12' : 'Total Pendapatan Aktual Setahun'} (${S.formatRp(annualBasisIncome)})</div>
          </div>
          <span class="status-pill status-netral tabular">Target/bln: ${S.formatRpCompact(monthlyBasisRef)}</span>
        </div>
        <div class="list" style="gap:10px">
          ${groupsMeta.map((g) => {
            const b = yearlyBudgetFor(g.key);
            const a = yearlyActuals[g.key];
            const ratio = b > 0 ? (a / b) * 100 : (a > 0 ? 100 : 0);
            const fillCls = ratio > 100 ? 'coral' : (ratio >= 80 ? 'amber' : '');
            const badge = b === 0
              ? '<span class="status-pill status-netral">— (N/A)</span>'
              : (ratio > 100
                  ? '<span class="status-pill status-kritis">Overbudget</span>'
                  : (ratio >= 80 ? '<span class="status-pill status-waspada">≥ 80%</span>' : '<span class="status-pill status-sehat">Aman</span>'));
            return `
              <div>
                <div class="row-between">
                  <strong><span class="kpi-dot" style="background:${g.color}"></span> ${S.esc(g.label)}</strong>
                  ${badge}
                </div>
                <div class="progress-track"><div class="progress-fill ${fillCls}" style="width:${Math.min(100, ratio).toFixed(1)}%"></div></div>
                <div class="row-between small muted tabular" style="margin-top:4px">
                  <span>Realisasi: <strong>${S.formatRp(a)}</strong></span>
                  <span>Anggaran: <strong>${S.formatRp(b)}</strong> (${b > 0 ? S.formatPct(ratio) : '—'})</span>
                </div>
              </div>
            `;
          }).join('')}
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0 0 10px">Grafik Alokasi Antar Bulan</h2>
        ${renderYearComparisonChart(yr.months, { mode: 'allocation', budgetMonthly: totalMonthlyTarget })}
      </section>

      <section class="card">
        <div class="row-between" style="margin-bottom:8px">
          <h2 class="section-title" style="margin:0">Matriks Perbandingan 12 Bulan</h2>
          <span class="muted small">Ketuk baris untuk detail bulanan</span>
        </div>
        <div class="table-scroll">
          <table class="ledger-table year-table">
            <thead>
              <tr>
                <th>Bulan</th>
                <th class="num">Pendapatan</th>
                <th class="num">Tetap</th>
                <th class="num">Variabel</th>
                <th class="num">Diskresioner</th>
                <th class="num">Tabung/Inv</th>
                <th class="num">Sisa</th>
              </tr>
            </thead>
            <tbody>
              ${yr.months.map((m) => {
                const savingAlloc = m.goalDeposits + m.investBuys;
                const rem = m.income - (m.expense + savingAlloc);
                return `
                  <tr class="clickable-row ${m.txCount === 0 ? 'muted-row' : ''}" data-jump-month="${S.esc(m.ym)}">
                    <td><strong>${S.esc(m.label)}</strong></td>
                    <td class="num tabular text-mint">${S.formatRpCompact(m.income)}</td>
                    <td class="num tabular">${S.formatRpCompact(m.expenseByBucket.TETAP)}</td>
                    <td class="num tabular">${S.formatRpCompact(m.expenseByBucket.VARIABEL)}</td>
                    <td class="num tabular">${S.formatRpCompact(m.expenseByBucket.DISKRESIONER)}</td>
                    <td class="num tabular text-violet">${S.formatRpCompact(savingAlloc)}</td>
                    <td class="num tabular ${m.txCount === 0 ? 'muted' : (rem >= 0 ? 'text-mint' : 'text-coral')}"><strong>${S.formatRpCompact(rem)}</strong></td>
                  </tr>
                `;
              }).join('')}
              <tr class="total-row">
                <td><strong>TOTAL</strong></td>
                <td class="num tabular text-mint"><strong>${S.formatRpCompact(yr.income)}</strong></td>
                <td class="num tabular"><strong>${S.formatRpCompact(yr.expenseByBucket.TETAP)}</strong></td>
                <td class="num tabular"><strong>${S.formatRpCompact(yr.expenseByBucket.VARIABEL)}</strong></td>
                <td class="num tabular"><strong>${S.formatRpCompact(yr.expenseByBucket.DISKRESIONER)}</strong></td>
                <td class="num tabular text-violet"><strong>${S.formatRpCompact(yearlyActuals.TABUNGAN)}</strong></td>
                <td class="num tabular ${(yr.income - yr.expense - yearlyActuals.TABUNGAN) >= 0 ? 'text-mint' : 'text-coral'}"><strong>${S.formatRpCompact(yr.income - yr.expense - yearlyActuals.TABUNGAN)}</strong></td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    `;
  }

  function renderAllocation(ctx) {
    const { selectedMonth, selectedYear, periodMode = 'month' } = ctx;
    if (periodMode === 'year') {
      return renderYearlyAllocation(selectedYear || selectedMonth.slice(0, 4));
    }
    const st = S.get();
    const cfg = st.budgetConfig;
    const sm = S.getSummaryForMonth(selectedMonth);
    const basisIncome = cfg.basis === 'FIXED_TARGET' ? Math.round(Number(cfg.fixedTargetIncome) || 0) : sm.income;
    const mandatoryDebt = S.getMandatoryMonthlyDebtDue();
    const annualReserve = S.getMonthlyAnnualReserve();

    const groupsMeta = [
      { key: 'TETAP', label: 'Kebutuhan Tetap', hint: `Termasuk cicilan (${S.formatRpCompact(mandatoryDebt)}) + sisihan tahunan (${S.formatRpCompact(annualReserve)})` },
      { key: 'VARIABEL', label: 'Kebutuhan Variabel', hint: 'Makan, transportasi, kebutuhan harian' },
      { key: 'DISKRESIONER', label: 'Diskresioner / Gaya Hidup', hint: 'Hiburan, kopi, hobi' },
      { key: 'TABUNGAN', label: 'Tabungan & Investasi', hint: 'Setoran target + beli investasi' },
      { key: 'CADANGAN', label: 'Dana Cadangan', hint: 'Buffer tak terduga & sinking fund' }
    ];

    const actuals = {
      TETAP: sm.expenseByBucket.TETAP + annualReserve,
      VARIABEL: sm.expenseByBucket.VARIABEL,
      DISKRESIONER: sm.expenseByBucket.DISKRESIONER,
      TABUNGAN: sm.goalDeposits + sm.investBuys,
      CADANGAN: 0
    };

    const budgetFor = (key) => {
      const val = Number(cfg.allocations[key]) || 0;
      return cfg.unit === 'RP' ? Math.round(val) : Math.round((basisIncome * val) / 100);
    };

    const varBudget = budgetFor('VARIABEL');
    const varRemaining = varBudget - actuals.VARIABEL;
    const today = S.jakartaTodayIso();
    const totalDays = S.daysInMonth(selectedMonth);
    const todayDay = selectedMonth === today.slice(0, 7) ? Number(today.slice(8, 10)) : 1;
    const remainingDays = Math.max(1, totalDays - todayDay + 1);
    const safeDailySpend = varBudget > 0 ? Math.round(varRemaining / remainingDays) : NaN;

    return `
      ${renderPeriodToggle('month')}
      ${renderMonthBar(selectedMonth)}

      <section class="card card-hero">
        <div class="row-between">
          <div>
            <div class="eyebrow">Batas Aman Pengeluaran Harian (Variabel)</div>
            <div class="hero-amount tabular ${Number.isFinite(safeDailySpend) && safeDailySpend < 0 ? 'text-coral' : 'text-lime'}">
              ${Number.isFinite(safeDailySpend) ? `${S.formatRp(safeDailySpend)}/hr` : '— (N/A)'}
            </div>
          </div>
          <span class="status-pill status-netral tabular">${remainingDays} hari tersisa</span>
        </div>
        <div class="muted small tabular">Sisa anggaran variabel: ${S.formatRp(varRemaining)} dari ${S.formatRp(varBudget)} • Basis pendapatan: <strong>${S.formatRp(basisIncome)}</strong></div>
      </section>

      <section class="card" style="display:flex;flex-direction:column;gap:12px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Pengaturan Alokasi &amp; Preset</h2>
          <div class="row-gap">
            <button class="btn ${cfg.preset === '50_30_20' ? 'btn-lime' : 'btn-surface'} btn-xs" data-budget-preset="50_30_20" type="button">50/30/20</button>
            <button class="btn ${cfg.preset === '40_30_20_10' ? 'btn-lime' : 'btn-surface'} btn-xs" data-budget-preset="40_30_20_10" type="button">40/30/20/10</button>
            <button class="btn ${cfg.preset === 'CUSTOM' ? 'btn-lime' : 'btn-surface'} btn-xs" data-budget-preset="CUSTOM" type="button">Kustom</button>
          </div>
        </div>
        <div class="form-grid">
          <div class="field">
            <label for="budgetBasisSelect">Basis Hitung</label>
            <select class="select" id="budgetBasisSelect">
              <option value="CURRENT_INCOME" ${cfg.basis === 'CURRENT_INCOME' ? 'selected' : ''}>Pendapatan Bulan Ini (${S.formatRpRaw(sm.income)})</option>
              <option value="FIXED_TARGET" ${cfg.basis === 'FIXED_TARGET' ? 'selected' : ''}>Target Pendapatan Tetap</option>
            </select>
          </div>
          <div class="field">
            <label for="budgetTargetInput">Target Pendapatan Tetap (Rp)</label>
            <input class="input tabular" id="budgetTargetInput" inputmode="numeric" value="${Math.round(Number(cfg.fixedTargetIncome) || 0).toLocaleString('id-ID')}" />
          </div>
          <div class="field span-full">
            <label>Satuan Input Kustom</label>
            <div class="row-gap">
              <button class="chip ${cfg.unit === 'PCT' ? 'active' : ''}" data-budget-unit="PCT" type="button">Persentase (%)</button>
              <button class="chip ${cfg.unit === 'RP' ? 'active' : ''}" data-budget-unit="RP" type="button">Nominal (Rp)</button>
            </div>
          </div>
        </div>
      </section>

      <div class="list">
        ${groupsMeta.map((g) => {
          const b = budgetFor(g.key);
          const a = actuals[g.key];
          const ratio = b > 0 ? (a / b) * 100 : (a > 0 ? 100 : 0);
          const cls = ratio > 100 ? 'coral' : (ratio >= 80 ? 'amber' : '');
          const badge = ratio > 100 ? '<span class="status-pill status-kritis">Overbudget</span>' : (ratio >= 80 ? '<span class="status-pill status-waspada">≥ 80%</span>' : '<span class="status-pill status-sehat">Aman</span>');
          return `
            <div class="card">
              <div class="row-between">
                <div class="min-0">
                  <strong>${S.esc(g.label)}</strong>
                  <div class="muted small">${S.esc(g.hint)}</div>
                </div>
                <div class="row-gap" style="flex-wrap:nowrap">
                  <input class="input tabular" data-budget-field="${g.key}" style="width:104px;min-height:38px;padding:6px 10px" inputmode="numeric" value="${cfg.allocations[g.key]}" aria-label="Alokasi ${S.esc(g.label)}" />
                  <span class="muted small">${cfg.unit === 'RP' ? 'Rp' : '%'}</span>
                  ${b > 0 ? badge : '<span class="status-pill status-netral">— (N/A)</span>'}
                </div>
              </div>
              <div class="progress-track"><div class="progress-fill ${cls}" style="width:${Math.min(100, ratio).toFixed(1)}%"></div></div>
              <div class="row-between small muted tabular" style="margin-top:6px">
                <span>Realisasi: <strong>${S.formatRp(a)}</strong></span>
                <span>Anggaran: <strong>${S.formatRp(b)}</strong> (${b > 0 ? S.formatPct(ratio) : '—'})</span>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;
  }

  function buildExpenseCatByBucket(txs) {
    const catByBucket = { TETAP: [], VARIABEL: [], DISKRESIONER: [] };
    const push = (b, label, val) => {
      if (!val || val <= 0) return;
      const existing = catByBucket[b].find((x) => x.label === label);
      if (existing) existing.amount += val;
      else catByBucket[b].push({ label, amount: val });
    };
    txs.forEach((t) => {
      if (t.type === 'EXPENSE') {
        const b = ['TETAP', 'VARIABEL', 'DISKRESIONER'].includes(S.getCategoryBucket(t)) ? S.getCategoryBucket(t) : 'DISKRESIONER';
        push(b, t.category || 'Lainnya', t.amount);
      } else if (t.type === 'DEBT_PAYMENT') {
        const fee = Math.round(Number(t.feeAmount) || 0);
        if (fee > 0) push('TETAP', 'Bunga & Biaya Admin', fee);
      } else if (t.type === 'GOAL_WITHDRAW' && t.isConsumeOutflow) {
        push('DISKRESIONER', t.category || 'Konsumsi Target', t.amount);
      }
    });
    return catByBucket;
  }

  function renderYearlyCashFlow(selectedYear) {
    const yr = S.getSummaryForYear(selectedYear);
    const incKeys = ['AKTIF', 'PASIF'];
    const incPcts = S.largestRemainderPercents(incKeys.map((k) => yr.incomeByBucket[k]), yr.income > 0 ? 100 : 0);
    const expBuckets = [
      { key: 'TETAP', label: 'Kebutuhan Tetap' },
      { key: 'VARIABEL', label: 'Kebutuhan Variabel' },
      { key: 'DISKRESIONER', label: 'Diskresioner / Gaya Hidup' }
    ];
    const expBucketPcts = S.largestRemainderPercents(expBuckets.map((b) => yr.expenseByBucket[b.key]), yr.expense > 0 ? 100 : 0);
    const catByBucket = buildExpenseCatByBucket(yr.txs);

    return `
      ${renderPeriodToggle('year')}
      ${renderYearBar(yr.year, yr.activeMonthCount)}

      <section class="grid-3">
        <div class="card">
          <div class="muted small">Total Arus Masuk</div>
          <div class="kpi-value tabular text-mint">${S.formatRp(yr.income)}</div>
          <div class="small muted tabular">Rata2 ${yr.activeMonthCount ? S.formatRpCompact(yr.avgIncome) + '/bln' : '—'}</div>
        </div>
        <div class="card">
          <div class="muted small">Total Arus Keluar</div>
          <div class="kpi-value tabular text-coral">${S.formatRp(yr.expense)}</div>
          <div class="small muted tabular">Rata2 ${yr.activeMonthCount ? S.formatRpCompact(yr.avgExpense) + '/bln' : '—'}</div>
        </div>
        <div class="card">
          <div class="muted small">Arus Bersih Tahunan</div>
          <div class="kpi-value tabular ${yr.surplus >= 0 ? 'text-mint' : 'text-coral'}">${S.formatRp(yr.surplus)}</div>
          <div class="small muted tabular">${Number.isFinite(yr.savingsRate) ? 'Rasio Tabungan ' + S.formatPct(yr.savingsRate) : '— (N/A)'}</div>
        </div>
      </section>

      ${yr.activeMonthCount > 0 ? `
      <section class="highlight-strip">
        <div class="card highlight-card">
          <span class="small muted">Pemasukan Tertinggi</span>
          <strong>${S.esc(yr.bestIncomeMonth.label)} ${S.esc(yr.year)}</strong>
          <span class="tabular text-mint">${S.formatRpCompact(yr.bestIncomeMonth.income)}</span>
        </div>
        <div class="card highlight-card">
          <span class="small muted">Pengeluaran Tertinggi</span>
          <strong>${S.esc(yr.peakExpenseMonth.label)} ${S.esc(yr.year)}</strong>
          <span class="tabular text-coral">${S.formatRpCompact(yr.peakExpenseMonth.expense)}</span>
        </div>
        <div class="card highlight-card">
          <span class="small muted">Surplus Terbaik</span>
          <strong>${S.esc(yr.bestSurplusMonth.label)} ${S.esc(yr.year)}</strong>
          <span class="tabular ${yr.bestSurplusMonth.surplus >= 0 ? 'text-mint' : 'text-coral'}">${S.formatRpCompact(yr.bestSurplusMonth.surplus)}</span>
        </div>
        <div class="card highlight-card">
          <span class="small muted">Bulan Terberat</span>
          <strong>${S.esc(yr.worstSurplusMonth.label)} ${S.esc(yr.year)}</strong>
          <span class="tabular ${yr.worstSurplusMonth.surplus >= 0 ? 'text-mint' : 'text-coral'}">${S.formatRpCompact(yr.worstSurplusMonth.surplus)}</span>
        </div>
      </section>` : ''}

      <section class="card">
        <h2 class="section-title" style="margin:0 0 10px">Perbandingan Arus Kas 12 Bulan</h2>
        ${renderYearComparisonChart(yr.months, { mode: 'cashflow' })}
      </section>

      <section class="card">
        <div class="row-between" style="margin-bottom:8px">
          <h2 class="section-title" style="margin:0">Rekap Antar Bulan (Jan–Des ${S.esc(yr.year)})</h2>
          <span class="muted small">Ketuk bulan untuk buka detail</span>
        </div>
        <div class="table-scroll">
          <table class="ledger-table year-table">
            <thead>
              <tr>
                <th>Bulan</th>
                <th class="num">Masuk</th>
                <th class="num">Keluar</th>
                <th class="num">Surplus</th>
                <th class="num">Rasio</th>
                <th class="num">Pinjaman</th>
                <th class="num">Bayar Pokok</th>
              </tr>
            </thead>
            <tbody>
              ${yr.months.map((m) => `
                <tr class="clickable-row ${m.txCount === 0 ? 'muted-row' : ''}" data-jump-month="${S.esc(m.ym)}">
                  <td><strong>${S.esc(m.label)}</strong></td>
                  <td class="num tabular text-mint">${S.formatRpCompact(m.income)}</td>
                  <td class="num tabular text-coral">${S.formatRpCompact(m.expense)}</td>
                  <td class="num tabular ${m.txCount === 0 ? 'muted' : (m.surplus >= 0 ? 'text-mint' : 'text-coral')}"><strong>${S.formatRpCompact(m.surplus)}</strong></td>
                  <td class="num tabular muted">${Number.isFinite(m.savingsRate) ? S.formatPct(m.savingsRate) : '—'}</td>
                  <td class="num tabular text-violet">${m.loanInflow > 0 ? S.formatRpCompact(m.loanInflow) : '—'}</td>
                  <td class="num tabular">${m.debtPrincipalPaid > 0 ? S.formatRpCompact(m.debtPrincipalPaid) : '—'}</td>
                </tr>
              `).join('')}
              <tr class="total-row">
                <td><strong>TOTAL</strong></td>
                <td class="num tabular text-mint"><strong>${S.formatRpCompact(yr.income)}</strong></td>
                <td class="num tabular text-coral"><strong>${S.formatRpCompact(yr.expense)}</strong></td>
                <td class="num tabular ${yr.surplus >= 0 ? 'text-mint' : 'text-coral'}"><strong>${S.formatRpCompact(yr.surplus)}</strong></td>
                <td class="num tabular"><strong>${Number.isFinite(yr.savingsRate) ? S.formatPct(yr.savingsRate) : '—'}</strong></td>
                <td class="num tabular text-violet"><strong>${S.formatRpCompact(yr.loanInflow)}</strong></td>
                <td class="num tabular"><strong>${S.formatRpCompact(yr.debtPrincipalPaid)}</strong></td>
              </tr>
              <tr class="avg-row">
                <td><em>Rata2/${yr.activeMonthCount || 0}b</em></td>
                <td class="num tabular">${yr.activeMonthCount ? S.formatRpCompact(yr.avgIncome) : '—'}</td>
                <td class="num tabular">${yr.activeMonthCount ? S.formatRpCompact(yr.avgExpense) : '—'}</td>
                <td class="num tabular">${yr.activeMonthCount ? S.formatRpCompact(yr.avgSurplus) : '—'}</td>
                <td class="num tabular">—</td>
                <td class="num tabular">${yr.activeMonthCount && yr.loanInflow ? S.formatRpCompact(Math.round(yr.loanInflow / yr.activeMonthCount)) : '—'}</td>
                <td class="num tabular">${yr.activeMonthCount && yr.debtPrincipalPaid ? S.formatRpCompact(Math.round(yr.debtPrincipalPaid / yr.activeMonthCount)) : '—'}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0 0 10px">Rincian Pemasukan Tahunan (100,0%)</h2>
        <div class="list">
          ${incKeys.map((k, idx) => `
            <div class="row-between">
              <strong>${k === 'AKTIF' ? 'Pendapatan Aktif' : 'Pendapatan Pasif'}</strong>
              <span class="tabular text-mint">${S.formatRp(yr.incomeByBucket[k])} <span class="muted">(${yr.income > 0 ? S.formatPct(incPcts[idx]) : '— (N/A)'})</span></span>
            </div>
          `).join('')}
        </div>
      </section>

      <section class="card" style="display:flex;flex-direction:column;gap:12px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Rincian Pengeluaran Tahunan (Jumlah % Sub = Induk)</h2>
          <span class="status-pill status-netral tabular">${yr.expense > 0 ? 'Total 100,0%' : '— (N/A)'}</span>
        </div>
        ${expBuckets.map((b, bi) => {
          const parentAmt = yr.expenseByBucket[b.key];
          const parentPct = expBucketPcts[bi];
          const subs = catByBucket[b.key].sort((x, y) => y.amount - x.amount);
          const subPcts = S.largestRemainderPercents(subs.map((x) => x.amount), parentPct);
          return `
            <div>
              <div class="row-between">
                <strong>${S.esc(b.label)}</strong>
                <span class="tabular"><strong>${S.formatRp(parentAmt)}</strong> <span class="muted">(${yr.expense > 0 ? S.formatPct(parentPct) : '—'})</span></span>
              </div>
              <div class="progress-track"><div class="progress-fill lavender" style="width:${Math.min(100, parentPct).toFixed(1)}%"></div></div>
              ${subs.map((sub, si) => `
                <div class="sub-row">
                  <span>${S.esc(sub.label)}</span>
                  <span class="tabular muted">${S.formatRp(sub.amount)} (${S.formatPct(subPcts[si])})</span>
                </div>
              `).join('')}
            </div>
          `;
        }).join('')}
      </section>

      <section class="card" style="display:flex;flex-direction:column;gap:8px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Arus Pendanaan &amp; Alokasi Tahunan (Non-Laba/Rugi)</h2>
          <span class="status-pill status-netral">Tidak Double Count</span>
        </div>
        <div class="sub-row"><span>Pencairan Pinjaman (menambah Kas &amp; Utang)</span><strong class="tabular text-violet">${S.formatRp(yr.loanInflow)}</strong></div>
        <div class="sub-row"><span>Pembayaran Pokok Utang (mengurangi Kas &amp; Utang)</span><strong class="tabular">${S.formatRp(yr.debtPrincipalPaid)}</strong></div>
        <div class="sub-row"><span>Alokasi / Setor Target Tabungan</span><strong class="tabular text-amber">${S.formatRp(yr.goalDeposits)}</strong></div>
        <div class="sub-row"><span>Pembelian / Beli Aset Investasi</span><strong class="tabular">${S.formatRp(yr.investBuys)}</strong></div>
      </section>
    `;
  }

  function renderCashFlow(ctx) {
    const { selectedMonth, selectedYear, periodMode = 'month' } = ctx;
    if (periodMode === 'year') {
      return renderYearlyCashFlow(selectedYear || selectedMonth.slice(0, 4));
    }
    const sm = S.getSummaryForMonth(selectedMonth);

    // Largest-remainder rounding for Income (Aktif vs Pasif)
    const incKeys = ['AKTIF', 'PASIF'];
    const incPcts = S.largestRemainderPercents(incKeys.map((k) => sm.incomeByBucket[k]), sm.income > 0 ? 100 : 0);

    // Largest-remainder rounding for Expense Buckets -> Categories
    const expBuckets = [
      { key: 'TETAP', label: 'Kebutuhan Tetap' },
      { key: 'VARIABEL', label: 'Kebutuhan Variabel' },
      { key: 'DISKRESIONER', label: 'Diskresioner / Gaya Hidup' }
    ];
    const expBucketPcts = S.largestRemainderPercents(expBuckets.map((b) => sm.expenseByBucket[b.key]), sm.expense > 0 ? 100 : 0);
    const catByBucket = buildExpenseCatByBucket(sm.txs);

    return `
      ${renderPeriodToggle('month')}
      ${renderMonthBar(selectedMonth)}
      ${renderEmptyMonthBanner(selectedMonth, sm.txs.length)}

      <section class="grid-3">
        <div class="card"><div class="muted">Arus Masuk</div><div class="kpi-value tabular text-lime">${S.formatRp(sm.income)}</div></div>
        <div class="card"><div class="muted">Arus Keluar</div><div class="kpi-value tabular text-coral">${S.formatRp(sm.expense)}</div></div>
        <div class="card"><div class="muted">Arus Bersih</div><div class="kpi-value tabular ${sm.surplus >= 0 ? 'text-lime' : 'text-coral'}">${S.formatRp(sm.surplus)}</div></div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0 0 10px">Rincian Pemasukan (Largest-Remainder 100,0%)</h2>
        <div class="list">
          ${incKeys.map((k, idx) => `
            <div class="row-between">
              <strong>${k === 'AKTIF' ? 'Pendapatan Aktif' : 'Pendapatan Pasif'}</strong>
              <span class="tabular text-lime">${S.formatRp(sm.incomeByBucket[k])} <span class="muted">(${sm.income > 0 ? S.formatPct(incPcts[idx]) : '— (N/A)'})</span></span>
            </div>
          `).join('')}
        </div>
      </section>

      <section class="card" style="display:flex;flex-direction:column;gap:12px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Rincian Pengeluaran (Jumlah % Sub = Induk)</h2>
          <span class="status-pill status-netral tabular">${sm.expense > 0 ? 'Total 100,0%' : '— (N/A)'}</span>
        </div>
        ${expBuckets.map((b, bi) => {
          const parentAmt = sm.expenseByBucket[b.key];
          const parentPct = expBucketPcts[bi];
          const subs = catByBucket[b.key].sort((x, y) => y.amount - x.amount);
          const subPcts = S.largestRemainderPercents(subs.map((x) => x.amount), parentPct);
          return `
            <div>
              <div class="row-between">
                <strong>${S.esc(b.label)}</strong>
                <span class="tabular"><strong>${S.formatRp(parentAmt)}</strong> <span class="muted">(${sm.expense > 0 ? S.formatPct(parentPct) : '—'})</span></span>
              </div>
              <div class="progress-track"><div class="progress-fill lavender" style="width:${Math.min(100, parentPct).toFixed(1)}%"></div></div>
              ${subs.map((sub, si) => `
                <div class="sub-row">
                  <span>${S.esc(sub.label)}</span>
                  <span class="tabular muted">${S.formatRp(sub.amount)} (${S.formatPct(subPcts[si])})</span>
                </div>
              `).join('')}
            </div>
          `;
        }).join('')}
      </section>

      <section class="card" style="display:flex;flex-direction:column;gap:8px">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Arus Pendanaan &amp; Alokasi (Non-Laba/Rugi)</h2>
          <span class="status-pill status-netral">Tidak Double Count</span>
        </div>
        <div class="sub-row"><span>Pencairan Pinjaman (menambah Kas &amp; Utang)</span><strong class="tabular text-violet">${S.formatRp(sm.loanInflow || 0)}</strong></div>
        <div class="sub-row"><span>Pembayaran Pokok Utang (mengurangi Kas &amp; Utang)</span><strong class="tabular">${S.formatRp(sm.debtPrincipalPaid || 0)}</strong></div>
        <div class="sub-row"><span>Alokasi / Setor Target Tabungan</span><strong class="tabular text-amber">${S.formatRp(sm.goalDeposits || 0)}</strong></div>
        <div class="sub-row"><span>Pembelian / Beli Aset Investasi</span><strong class="tabular">${S.formatRp(sm.investBuys || 0)}</strong></div>
      </section>
    `;
  }

  function renderBalanceSheet() {
    const st = S.get();
    const nw = S.getNetWorthData();

    return `
      <section class="card card-hero">
        <div class="eyebrow">Kekayaan Bersih (Total Aset − Total Kewajiban)</div>
        <div class="hero-amount tabular">${S.formatRp(nw.netWorth)}</div>
        <div class="row-gap muted tabular small">
          <span>Total Aset: <strong class="text-lime">${S.formatRp(nw.totalAssets)}</strong></span>
          <span>•</span>
          <span>Total Kewajiban: <strong class="text-coral">${S.formatRp(nw.totalDebts)}</strong></span>
        </div>
      </section>

      <h2 class="section-title">Aset</h2>
      <div class="list">
        <div class="list-item"><div><strong>Kas, Bank &amp; E-Wallet (Likuid)</strong></div><strong class="tabular">${S.formatRp(nw.liquidAssets)}</strong></div>
        <div class="list-item"><div><strong>Saldo RDN / Kas Investasi</strong><div class="list-item-sub">Terpisah dari nilai pasar portofolio</div></div><strong class="tabular">${S.formatRp(nw.rdn)}</strong></div>
        <div class="list-item"><div><strong>Portofolio Investasi (Nilai Pasar)</strong></div><strong class="tabular text-lime">${S.formatRp(nw.portfolioMarket)}</strong></div>
        <div class="list-item"><div><strong>Piutang / Talangan Aktif</strong></div><strong class="tabular">${S.formatRp(nw.receivablesTotal)}</strong></div>
        <div class="list-item"><div><strong>Aset Tetap (Termasuk Hasil Kapitalisasi Target)</strong></div><strong class="tabular">${S.formatRp(nw.fixedAssetsTotal)}</strong></div>
      </div>

      ${st.fixedAssets.length ? `
        <div class="list">
          ${st.fixedAssets.map((fa) => `
            <div class="sub-row">
              <span>${S.esc(fa.name)} (${S.esc(S.formatDateShortId(fa.acquiredDate))})</span>
              <strong class="tabular">${S.formatRp(fa.value)}</strong>
            </div>
          `).join('')}
        </div>
      ` : ''}

      <div class="row-between">
        <h2 class="section-title" style="margin:0">Utang &amp; Kewajiban</h2>
        <button class="btn btn-surface btn-sm" data-action="open-add-debt" type="button">${SVG.plus} Tambah Utang</button>
      </div>
      <div class="list">
        <div class="list-item">
          <div><strong>Tagihan PayLater / Kartu Kredit</strong><div class="list-item-sub">Otomatis dari transaksi akun LIABILITY_CARD</div></div>
          <strong class="tabular text-coral">${S.formatRp(nw.cardDebt)}</strong>
        </div>
        ${st.debts.map((d) => `
          <div class="list-item">
            <div>
              <strong>${S.esc(d.name)}</strong>
              <div class="list-item-sub tabular">Cicilan wajib ${S.formatRp(d.monthlyDue)}/bln${d.interestRate ? ` • Bunga ${d.interestRate}%` : ''}</div>
            </div>
            <div class="row-gap" style="gap:4px">
              <strong class="tabular text-coral">${S.formatRp(d.balance)}</strong>
              <button class="del-btn" data-del-debt="${S.esc(d.id)}" aria-label="Hapus utang" type="button">${SVG.trash}</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderYearlyRatios(selectedYear) {
    const yr = S.getSummaryForYear(selectedYear);
    const mandatoryDebtMonthly = S.getMandatoryMonthlyDebtDue();
    const deficitMonths = yr.months.filter((m) => m.txCount > 0 && m.surplus < 0).length;
    const avgDsr = yr.avgIncome > 0 ? (mandatoryDebtMonthly / yr.avgIncome) * 100 : NaN;

    return `
      ${renderPeriodToggle('year')}
      ${renderYearBar(yr.year, yr.activeMonthCount)}

      <section class="grid-4">
        <div class="card">
          <div class="muted small">Rasio Tabungan Tahunan</div>
          <div class="kpi-value tabular ${!Number.isFinite(yr.savingsRate) ? '' : (yr.savingsRate >= 20 ? 'text-mint' : (yr.savingsRate >= 0 ? 'text-amber' : 'text-coral'))}">${Number.isFinite(yr.savingsRate) ? S.formatPct(yr.savingsRate) : '— (N/A)'}</div>
          <div class="small muted">Target ≥ 20%</div>
        </div>
        <div class="card">
          <div class="muted small">DSR Rata-Rata / bln</div>
          <div class="kpi-value tabular ${!Number.isFinite(avgDsr) ? '' : (avgDsr <= 30 ? 'text-mint' : (avgDsr <= 40 ? 'text-amber' : 'text-coral'))}">${Number.isFinite(avgDsr) ? S.formatPct(avgDsr) : '— (N/A)'}</div>
          <div class="small muted">Cicilan wajib ${S.formatRpCompact(mandatoryDebtMonthly)}/bln</div>
        </div>
        <div class="card">
          <div class="muted small">Bulan Defisit</div>
          <div class="kpi-value tabular ${deficitMonths === 0 ? 'text-mint' : 'text-coral'}">${deficitMonths} / ${yr.activeMonthCount}</div>
          <div class="small muted">Dari bulan aktif</div>
        </div>
        <div class="card">
          <div class="muted small">Surplus Bersih Setahun</div>
          <div class="kpi-value tabular ${yr.surplus >= 0 ? 'text-mint' : 'text-coral'}">${S.formatRpCompact(yr.surplus)}</div>
          <div class="small muted">Rata2 ${yr.activeMonthCount ? S.formatRpCompact(yr.avgSurplus) + '/bln' : '—'}</div>
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0 0 10px">Tren Rasio Tabungan Antar Bulan</h2>
        <div class="list" style="gap:8px">
          ${yr.months.map((m) => {
            const sr = m.savingsRate;
            const dsr = m.income > 0 ? (mandatoryDebtMonthly / m.income) * 100 : NaN;
            const status = !Number.isFinite(sr)
              ? '<span class="status-pill status-netral">N/A</span>'
              : (sr >= 20 ? '<span class="status-pill status-sehat">Sehat</span>' : (sr >= 0 ? '<span class="status-pill status-waspada">Waspada</span>' : '<span class="status-pill status-kritis">Defisit</span>'));
            const barWidth = Number.isFinite(sr) ? Math.min(100, Math.abs(sr)) : 0;
            const barColor = !Number.isFinite(sr) ? 'transparent' : (sr >= 20 ? 'var(--pop-mint)' : (sr >= 0 ? 'var(--pop-amber)' : 'var(--pop-coral)'));
            return `
              <button class="rate-bar-row ${m.txCount === 0 ? 'empty' : ''}" data-jump-month="${S.esc(m.ym)}" type="button">
                <span class="rate-month"><strong>${S.esc(m.label)}</strong></span>
                <div class="rate-track-wrap">
                  <div class="progress-track" style="margin:0;height:8px"><div class="progress-fill" style="width:${barWidth.toFixed(1)}%;background:${barColor}"></div></div>
                  <div class="small muted tabular" style="display:flex;justify-content:space-between;margin-top:3px">
                    <span>Tabungan: ${Number.isFinite(sr) ? S.formatPct(sr) : '—'}</span>
                    <span>DSR: ${Number.isFinite(dsr) ? S.formatPct(dsr) : '—'}</span>
                    <span>${S.formatRpCompact(m.surplus)}</span>
                  </div>
                </div>
                ${status}
              </button>
            `;
          }).join('')}
        </div>
      </section>
    `;
  }

  function renderRatios(ctx) {
    const { selectedMonth, selectedYear, periodMode = 'month' } = ctx;
    if (periodMode === 'year') {
      return renderYearlyRatios(selectedYear || selectedMonth.slice(0, 4));
    }
    const nw = S.getNetWorthData();
    const sm = S.getSummaryForMonth(selectedMonth);
    const avgExpense = (() => {
      let sum = 0; let count = 0;
      for (let i = 0; i < 3; i++) {
        const s = S.getSummaryForMonth(S.shiftMonth(selectedMonth, -i));
        if (s.expense > 0) { sum += s.expense; count++; }
      }
      return count > 0 ? Math.round(sum / count) : 0;
    })();
    const mandatoryDebtMonthly = S.getMandatoryMonthlyDebtDue();

    const savingsRatio = sm.income > 0 ? (sm.surplus / sm.income) * 100 : NaN;
    const emergencyMonths = avgExpense > 0 ? nw.liquidAssets / avgExpense : NaN;
    const debtRatio = nw.totalAssets > 0 ? (nw.totalDebts / nw.totalAssets) * 100 : NaN;
    // Prospective DSR: total mandatory monthly debt installments ÷ monthly income
    const dsrProspective = sm.income > 0 ? (mandatoryDebtMonthly / sm.income) * 100 : NaN;
    const investRatio = nw.totalAssets > 0 ? (nw.portfolioMarket / nw.totalAssets) * 100 : NaN;

    const cards = [
      {
        title: 'Rasio Tabungan',
        value: S.formatPct(savingsRatio),
        target: 'Target ≥ 20%',
        status: !Number.isFinite(savingsRatio) ? 'netral' : savingsRatio >= 20 ? 'sehat' : savingsRatio >= 0 ? 'waspada' : 'kritis',
        desc: sm.income <= 0 ? 'Pendapatan bulan ini Rp0 — tidak dapat dihitung.' : 'Persentase pemasukan yang berhasil disisihkan.'
      },
      {
        title: 'DSR Prospektif (Beban Cicilan)',
        value: S.formatPct(dsrProspective),
        target: 'Target ≤ 30%',
        status: !Number.isFinite(dsrProspective) ? 'netral' : dsrProspective <= 30 ? 'sehat' : dsrProspective <= 40 ? 'waspada' : 'kritis',
        desc: `Cicilan wajib aktif ${S.formatRp(mandatoryDebtMonthly)}/bln ÷ pendapatan bulan ini.`
      },
      {
        title: 'Dana Darurat (Likuiditas)',
        value: Number.isFinite(emergencyMonths) ? `${emergencyMonths.toLocaleString('id-ID', { maximumFractionDigits: 1 })} bln` : '— (N/A)',
        target: '3–6 bln (Lajang) / 6–12 bln (Keluarga)',
        status: !Number.isFinite(emergencyMonths) ? 'netral' : emergencyMonths >= 6 ? 'sehat' : emergencyMonths >= 3 ? 'waspada' : 'kritis',
        desc: 'Lama aset likuid menutup rata-rata pengeluaran 3 bulan.'
      },
      {
        title: 'Rasio Utang terhadap Aset',
        value: S.formatPct(debtRatio),
        target: 'Target ≤ 35%',
        status: !Number.isFinite(debtRatio) ? 'netral' : debtRatio <= 35 ? 'sehat' : debtRatio <= 60 ? 'waspada' : 'kritis',
        desc: 'Termasuk sisa pinjaman & saldo PayLater / Kartu Kredit.'
      },
      {
        title: 'Porsi Aset Investasi',
        value: S.formatPct(investRatio),
        target: 'Target ≥ 30%',
        status: !Number.isFinite(investRatio) ? 'netral' : investRatio >= 30 ? 'sehat' : investRatio >= 15 ? 'waspada' : 'kritis',
        desc: 'Nilai pasar portofolio dibagi total aset (RDN terpisah).'
      }
    ];

    const labelMap = { sehat: 'Sehat', waspada: 'Waspada', kritis: 'Kritis', netral: 'N/A' };

    return `
      ${renderPeriodToggle('month')}
      ${renderMonthBar(selectedMonth)}
      <div class="grid-2">
        ${cards.map((c) => `
          <div class="card">
            <div class="row-between">
              <strong style="font-size:0.93rem">${S.esc(c.title)}</strong>
              <span class="status-pill status-${c.status}">${labelMap[c.status]}</span>
            </div>
            <div class="kpi-value tabular">${S.esc(c.value)}</div>
            <div class="muted small" style="margin-top:4px"><strong>${S.esc(c.target)}</strong> • ${S.esc(c.desc)}</div>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderRecurring() {
    const st = S.get();
    const accMap = Object.fromEntries(st.accounts.map((a) => [a.id, a.name]));
    const monthlyReserveTotal = S.getMonthlyAnnualReserve();

    return `
      <section class="card card-hero">
        <div class="row-between">
          <div>
            <div class="eyebrow">Total Sisihan Tahunan per Bulan</div>
            <div class="hero-amount tabular text-lime">${S.formatRp(monthlyReserveTotal)}/bln</div>
          </div>
          <div class="row-gap">
            <button class="btn btn-lime btn-sm" data-action="open-add-recurring" type="button">${SVG.plus} Rutin Bulanan</button>
            <button class="btn btn-surface btn-sm" data-action="open-add-annual" type="button">${SVG.plus} Tagihan Tahunan</button>
          </div>
        </div>
        <div class="muted small">Otomatis masuk ke perhitungan <strong>Kebutuhan Tetap</strong> pada menu Alokasi Bulanan.</div>
      </section>

      <h2 class="section-title">Rutin Bulanan (Auto-Generate Tgl 1–28)</h2>
      <div class="list">
        ${st.recurringRules.length ? st.recurringRules.map((r) => `
          <div class="list-item">
            <div class="min-0">
              <strong>${S.esc(r.title)}</strong>
              <div class="list-item-sub">Tgl ${r.dayOfMonth} • ${S.esc(accMap[r.accountId] || 'Akun')}${r.endMonth ? ` • Sampai ${S.esc(S.formatMonthFull(r.endMonth))}` : ' • Tanpa batas'}</div>
            </div>
            <div class="row-gap" style="flex-wrap:nowrap">
              <strong class="tabular ${r.type === 'INCOME' ? 'text-lime' : 'text-coral'}">${r.type === 'INCOME' ? '+' : '-'}${S.formatRp(r.amount)}</strong>
              <button class="del-btn" data-del-recurring="${S.esc(r.id)}" aria-label="Hapus aturan rutin" type="button">${SVG.trash}</button>
            </div>
          </div>
        `).join('') : '<div class="card muted small">Belum ada transaksi rutin bulanan.</div>'}
      </div>

      <h2 class="section-title">Sinking Fund Tahunan (STNK, PBB, Servis, Premi Asuransi)</h2>
      <div class="list">
        ${st.annualBills.length ? st.annualBills.map((b) => {
          const diff = S.daysUntilIso(b.dueDate);
          let pill = '<span class="status-pill status-sehat">Aman</span>';
          if (diff < 0) pill = `<span class="status-pill status-kritis">Lewat ${Math.abs(diff)} hr</span>`;
          else if (diff <= 7) pill = `<span class="status-pill status-kritis">H-${diff}</span>`;
          else if (diff <= 14) pill = `<span class="status-pill status-waspada">H-${diff}</span>`;
          else if (diff <= 30) pill = `<span class="status-pill status-waspada">H-${diff}</span>`;
          return `
            <div class="card">
              <div class="row-between">
                <div class="min-0">
                  <strong>${S.esc(b.name)}</strong>
                  <div class="muted small tabular">Jatuh tempo ${S.esc(S.formatDateShortId(b.dueDate))} • Sisihan: <strong>${S.formatRp(Math.round(b.annualAmount / 12))}/bln</strong></div>
                </div>
                ${pill}
              </div>
              <div class="row-between" style="margin-top:10px">
                <strong class="tabular">${S.formatRp(b.annualAmount)} / thn</strong>
                <div class="row-gap">
                  <button class="btn btn-lime btn-xs" data-pay-annual="${S.esc(b.id)}" type="button">Catat Pembayaran</button>
                  <button class="btn btn-danger btn-xs" data-del-annual="${S.esc(b.id)}" type="button">Hapus</button>
                </div>
              </div>
            </div>
          `;
        }).join('') : '<div class="card muted small">Belum ada sinking fund tahunan.</div>'}
      </div>
    `;
  }

  function renderSettings(ctx) {
    const st = S.get();
    const theme = S.getTheme();
    const cloudStatus = ctx.cloudStatus || {};
    const online = typeof navigator !== 'undefined' ? navigator.onLine : true;
    const pending = cloudStatus.pendingCount || 0;

    const syncStateText = cloudStatus.signedIn
      ? (cloudStatus.syncing
          ? 'Sedang menyinkronkan ke Firebase Firestore...'
          : (!online
              ? `Offline — ${pending} perubahan tersimpan lokal dan akan otomatis terkirim saat internet aktif.`
              : (pending > 0
                  ? `${pending} perubahan menunggu dikirim ke cloud.`
                  : (cloudStatus.lastSyncTime
                      ? `Tersinkron otomatis pukul ${cloudStatus.lastSyncTime}.`
                      : 'Terhubung ke Firebase Firestore.'))))
      : 'Masuk dengan Google agar data lokal Anda otomatis tersinkron ke HP Android, iOS, macOS & Windows.';

    return `
      <section class="card">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Sinkronisasi Cloud (Firestore)</h2>
          <span class="status-pill ${cloudStatus.signedIn ? (online ? 'status-sehat' : 'status-waspada') : 'status-netral'}">
            ${cloudStatus.signedIn ? (online ? 'Aktif' : 'Offline') : 'Lokal'}
          </span>
        </div>
        <p class="muted" style="margin:8px 0 4px">
          ${cloudStatus.signedIn ? `Akun: <strong>${S.esc(cloudStatus.email || 'Akun Google')}</strong>` : 'Mode offline-first: data langsung tersimpan lokal dan otomatis disinkronkan saat online.'}
        </p>
        <p class="muted small" style="margin:0 0 12px">${S.esc(syncStateText)}</p>
        <div class="row-gap">
          ${cloudStatus.signedIn
            ? `<button class="btn btn-lime btn-sm" id="btnCloudSyncNow" type="button" ${cloudStatus.syncing ? 'disabled' : ''}>${cloudStatus.syncing ? 'Menyinkronkan...' : 'Sinkronkan Sekarang'}</button>
               <button class="btn btn-surface btn-sm" id="btnCloudSignOut" type="button">Keluar Akun</button>`
            : `<button class="btn btn-lime btn-sm" id="btnCloudSignIn" type="button">Masuk dengan Google</button>`}
        </div>
        ${cloudStatus.lastError ? `<div class="banner-warn" style="margin-top:10px"><span>${S.esc(cloudStatus.lastError)}</span></div>` : ''}
      </section>

      <section class="card" style="display:flex;flex-direction:column;gap:14px">
        <h2 class="section-title" style="margin:0">Tampilan &amp; Tema</h2>

        <div>
          <div class="muted small" style="margin-bottom:6px"><strong>Mode Warna</strong></div>
          <div class="row-gap">
            ${[
              ['dark', 'Dark Matte'],
              ['amoled', 'AMOLED Pure Black'],
              ['light', 'Light Bersih'],
              ['system', 'Ikuti Sistem']
            ].map(([k, lbl]) => `<button class="chip ${theme.mode === k ? 'active' : ''}" data-theme-mode="${k}" type="button">${lbl}</button>`).join('')}
          </div>
        </div>

        <div>
          <div class="muted small" style="margin-bottom:6px"><strong>Aksen Warna</strong></div>
          <div class="swatch-grid">
            ${S.ACCENT_PRESETS.map((p) => `
              <button class="swatch-btn ${theme.accentHex.toLowerCase() === p.hex.toLowerCase() ? 'active' : ''}"
                data-theme-accent="${p.hex}" style="background:${p.hex}" title="${p.label}" aria-label="Aksen ${p.label}" type="button"></button>
            `).join('')}
            <label class="btn btn-surface btn-xs" style="cursor:pointer">
              Kustom
              <input type="color" id="customAccentPicker" value="${S.esc(theme.accentHex)}" style="width:24px;height:24px;border:none;background:none;padding:0;cursor:pointer" />
            </label>
          </div>
        </div>

        <div class="form-grid">
          <div class="field">
            <label>Kepadatan Tata Letak</label>
            <div class="row-gap">
              <button class="chip ${theme.density === 'comfortable' ? 'active' : ''}" data-theme-density="comfortable" type="button">Nyaman</button>
              <button class="chip ${theme.density === 'compact' ? 'active' : ''}" data-theme-density="compact" type="button">Padat</button>
            </div>
          </div>
          <div class="field">
            <label>Radius Kartu</label>
            <div class="row-gap">
              <button class="chip ${theme.radius === 'round' ? 'active' : ''}" data-theme-radius="round" type="button">Bulat</button>
              <button class="chip ${theme.radius === 'sharp' ? 'active' : ''}" data-theme-radius="sharp" type="button">Tegas</button>
            </div>
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0">Master Data &amp; Kurs Valas</h2>
        <div class="form-grid" style="margin-top:10px">
          <div class="field">
            <label for="usdRateInput">Kurs USD → IDR (untuk saham AS)</label>
            <input class="input tabular" id="usdRateInput" inputmode="numeric" value="${Math.round(Number(st.usdToIdrRate) || 16200).toLocaleString('id-ID')}" />
          </div>
          <div class="field" style="justify-content:flex-end">
            <button class="btn btn-surface" data-action="save-usd-rate" type="button">Simpan Kurs</button>
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0">Cadangan &amp; Ekspor Data</h2>
        <p class="muted small" style="margin:6px 0 12px">Simpan salinan JSON/CSV, atau impor &amp; sinkronkan file <strong>backup NeracaKu</strong> maupun <strong>JSON v2</strong> (<code>cadangan-keuangan-*.json</code>) dari aplikasi lain.</p>
        <div class="row-gap">
          <button class="btn btn-surface btn-sm" data-action="export-json" type="button">Ekspor JSON</button>
          <button class="btn btn-surface btn-sm" data-action="export-csv" type="button">Ekspor CSV</button>
          <label class="btn btn-lime btn-sm" style="cursor:pointer">
            Impor / Sinkronkan JSON
            <input id="importJsonInput" type="file" accept=".json,application/json" style="display:none" />
          </label>
          <button class="btn btn-surface btn-sm" id="settingsInstallBtn" type="button">Instal Aplikasi</button>
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin:0">Data Demo &amp; Reset</h2>
        <p class="muted small" style="margin:6px 0 12px">Status saat ini: <strong>${st.isDemo ? 'Memuat Data Demo' : 'Data Pribadi'}</strong> (${st.transactions.length} transaksi, ${st.investments.length} aset investasi).</p>
        <div class="row-gap">
          <button class="btn btn-surface btn-sm" data-action="load-demo" type="button">Muat Ulang Data Demo</button>
          <button class="btn btn-danger btn-sm" data-action="clear-all" type="button">Hapus Semua Data</button>
        </div>
      </section>
    `;
  }

  window.NeracaKuViewsMore = {
    renderPortfolio,
    renderAllocation,
    renderCashFlow,
    renderBalanceSheet,
    renderRatios,
    renderRecurring,
    renderSettings
  };
})();
