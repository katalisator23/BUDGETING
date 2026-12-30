// NeracaKu v4 — App Controller, Modals, Theme & Privacy Engine, Cloud Sync Wiring
(() => {
  'use strict';

  const S = window.NeracaKuState;
  const VC = window.NeracaKuViewsCore;
  const VM = window.NeracaKuViewsMore;
  const { SVG } = VC;

  const VIEW_TITLES = {
    analytics: 'Analitik',
    transactions: 'Riwayat Transaksi',
    accounts: 'Rekening & Saldo',
    savings: 'Tabungan & Pos',
    portfolio: 'Portofolio Investasi',
    allocation: 'Alokasi Bulanan',
    recurring: 'Rutin & Tahunan',
    cashflow: 'Arus Kas',
    balance: 'Neraca',
    ratios: 'Rasio Sehat',
    settings: 'Setelan'
  };

  let currentView = 'analytics';
  let selectedMonth = S.currentMonthKey();
  let selectedChartMonth = S.currentMonthKey();
  let txFilterType = 'ALL';
  let txSearch = '';
  let showInactiveAccounts = false;
  let selectedDonutClass = null;
  let deferredInstallPrompt = null;
  let cloudStatus = {
    signedIn: false,
    email: '',
    online: typeof navigator !== 'undefined' ? navigator.onLine : true,
    syncing: false,
    pendingCount: 0,
    lastSyncTime: null,
    lastError: null
  };

  // Run recurring auto-generation for current month (respects dismissedPeriods)
  S.autoGenerateRecurringForMonth(S.currentMonthKey());

  // Theme & Privacy
  function resolveThemeMode(mode) {
    if (mode === 'system') {
      try {
        return window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark';
      } catch (_) {
        return 'dark';
      }
    }
    return ['dark', 'amoled', 'light'].includes(mode) ? mode : 'dark';
  }

  function applyTheme() {
    const t = S.getTheme();
    const resolved = resolveThemeMode(t.mode);
    const root = document.documentElement;
    if (root && root.setAttribute) {
      root.setAttribute('data-theme', resolved);
      root.setAttribute('data-density', t.density === 'compact' ? 'compact' : 'comfortable');
      root.setAttribute('data-radius', t.radius === 'sharp' ? 'sharp' : 'round');
      const { r, g, b } = S.hexToRgb(t.accentHex);
      root.style?.setProperty('--accent', t.accentHex);
      root.style?.setProperty('--accent-ink', S.contrastInk(t.accentHex));
      root.style?.setProperty('--accent-soft', `rgba(${r}, ${g}, ${b}, ${resolved === 'light' ? '0.18' : '0.14'})`);
      root.style?.setProperty('--accent-border', `rgba(${r}, ${g}, ${b}, 0.40)`);
    }
    const metaTheme = document.getElementById('metaThemeColor');
    if (metaTheme && metaTheme.setAttribute) {
      metaTheme.setAttribute('content', resolved === 'amoled' ? '#000000' : (resolved === 'light' ? '#FFFFFF' : '#09090B'));
    }
    const privBtn = document.getElementById('btnPrivacy');
    const privIcon = document.getElementById('privacyIcon');
    if (privBtn) privBtn.classList.toggle('active', S.isPrivate());
    if (privIcon) {
      privIcon.innerHTML = S.isPrivate()
        ? '<path d="M17.94 17.94A10.94 10.94 0 0 1 12 19c-6.5 0-10-7-10-7a21.8 21.8 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c6.5 0 10 7 10 7a21.8 21.8 0 0 1-2.16 3.19M1 1l22 22"/>'
        : '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>';
    }
  }

  // Toast
  let toastTimer = null;
  function showToast(msg) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2800);
  }

  function queueCloud(op) {
    if (window.NeracaKuCloud && typeof window.NeracaKuCloud.enqueue === 'function') {
      window.NeracaKuCloud.enqueue(op);
    }
  }

  function updateSyncLabel() {
    const online = typeof navigator !== 'undefined' ? navigator.onLine : true;
    const pending = cloudStatus.pendingCount || 0;
    let label = online ? 'Lokal • Tersimpan' : 'Lokal • Offline';
    if (cloudStatus.signedIn) {
      if (cloudStatus.syncing) label = 'Menyinkronkan...';
      else if (!online) label = pending > 0 ? `Offline • ${pending} tertunda` : 'Offline • Tersimpan';
      else if (pending > 0) label = `${pending} tertunda • Online`;
      else if (cloudStatus.lastSyncTime) label = `Tersinkron ${cloudStatus.lastSyncTime}`;
      else label = 'Cloud • Terhubung';
    } else if (!online && pending > 0) {
      label = `Offline • ${pending} tertunda`;
    }
    const el1 = document.getElementById('syncStatus');
    const el2 = document.getElementById('sidebarSyncStatus');
    if (el1) el1.textContent = label;
    if (el2) el2.textContent = label;
  }

  // Modal helpers
  function openModal(html, onBind, wide = false) {
    const backdrop = document.getElementById('modalBackdrop');
    const sheet = document.getElementById('modalSheet');
    if (!backdrop || !sheet) return;
    sheet.classList.toggle('wide', !!wide);
    sheet.innerHTML = html;
    backdrop.classList.remove('hidden');
    if (onBind) onBind(sheet);
  }

  function closeModal() {
    const backdrop = document.getElementById('modalBackdrop');
    const sheet = document.getElementById('modalSheet');
    if (backdrop) backdrop.classList.add('hidden');
    if (sheet) {
      sheet.innerHTML = '';
      sheet.classList.remove('wide');
    }
  }

  // Helper: Grouped Account <option> list (locked to Master ID)
  function buildAccountOptions(selectedId = '', filterGroups = null) {
    const st = S.get();
    const groups = filterGroups || ['CASH', 'BANK', 'EWALLET', 'RDN', 'LIABILITY_CARD'];
    return groups.map((gKey) => {
      const accs = st.accounts.filter((a) => a.group === gKey && (a.active || a.id === selectedId));
      if (!accs.length) return '';
      return `<optgroup label="${S.esc(S.ACCOUNT_GROUP_META[gKey].label)}">
        ${accs.map((a) => `<option value="${S.esc(a.id)}" ${a.id === selectedId ? 'selected' : ''}>${S.esc(a.name)}</option>`).join('')}
      </optgroup>`;
    }).join('');
  }

  function buildCategoryOptions(kind, selectedId = '') {
    const st = S.get();
    const cats = st.categories.filter((c) => c.kind === kind);
    const buckets = kind === 'INCOME'
      ? [['AKTIF', 'Pendapatan Aktif'], ['PASIF', 'Pendapatan Pasif']]
      : [['TETAP', 'Kebutuhan Tetap'], ['VARIABEL', 'Kebutuhan Variabel'], ['DISKRESIONER', 'Diskresioner / Gaya Hidup']];
    return buckets.map(([bk, lbl]) => {
      const list = cats.filter((c) => c.bucket === bk);
      if (!list.length) return '';
      return `<optgroup label="${S.esc(lbl)}">
        ${list.map((c) => `<option value="${S.esc(c.id)}" ${c.id === selectedId ? 'selected' : ''}>${S.esc(c.name)}</option>`).join('')}
      </optgroup>`;
    }).join('');
  }

  // Main render
  function render() {
    applyTheme();
    const titleEl = document.getElementById('pageTitle');
    if (titleEl) titleEl.textContent = VIEW_TITLES[currentView] || 'NeracaKu';
    document.querySelectorAll('[data-nav]').forEach((el) => {
      el.classList.toggle('active', el.getAttribute('data-nav') === currentView);
    });
    const backBtn = document.getElementById('btnBack');
    if (backBtn && backBtn.style) backBtn.style.opacity = currentView === 'analytics' ? '0.45' : '1';

    const ctx = {
      selectedMonth,
      selectedChartMonth,
      txFilterType,
      txSearch,
      showInactiveAccounts,
      selectedDonutClass,
      cloudStatus
    };

    const content = document.getElementById('appContent');
    if (!content) return;
    if (currentView === 'analytics') content.innerHTML = VC.renderAnalytics(ctx);
    else if (currentView === 'transactions') content.innerHTML = VC.renderTransactions(ctx);
    else if (currentView === 'accounts') content.innerHTML = VC.renderAccounts(ctx);
    else if (currentView === 'savings') content.innerHTML = VC.renderSavings();
    else if (currentView === 'portfolio') content.innerHTML = VM.renderPortfolio(ctx);
    else if (currentView === 'allocation') content.innerHTML = VM.renderAllocation(ctx);
    else if (currentView === 'recurring') content.innerHTML = VM.renderRecurring();
    else if (currentView === 'cashflow') content.innerHTML = VM.renderCashFlow(ctx);
    else if (currentView === 'balance') content.innerHTML = VM.renderBalanceSheet();
    else if (currentView === 'ratios') content.innerHTML = VM.renderRatios(ctx);
    else if (currentView === 'settings') content.innerHTML = VM.renderSettings(ctx);

    bindDynamicListeners();
  }

  function bindDynamicListeners() {
    const searchInput = document.getElementById('txSearchInput');
    if (searchInput) {
      searchInput.addEventListener('input', (e) => {
        const pos = e.target.selectionStart;
        txSearch = e.target.value;
        render();
        const next = document.getElementById('txSearchInput');
        if (next) {
          next.focus();
          try { next.setSelectionRange(pos, pos); } catch (_) {}
        }
      });
    }

    const togInact = document.getElementById('toggleInactiveAccounts');
    if (togInact) {
      togInact.addEventListener('change', (e) => {
        showInactiveAccounts = !!e.target.checked;
        render();
      });
    }

    const basisSel = document.getElementById('budgetBasisSelect');
    if (basisSel) {
      basisSel.addEventListener('change', (e) => {
        const st = S.get();
        S.save({ ...st, budgetConfig: { ...st.budgetConfig, basis: e.target.value } });
        render();
      });
    }

    const targetInput = document.getElementById('budgetTargetInput');
    if (targetInput) {
      targetInput.addEventListener('change', (e) => {
        const st = S.get();
        const val = S.parseAmountId(e.target.value);
        if (val > 0) {
          S.save({ ...st, budgetConfig: { ...st.budgetConfig, fixedTargetIncome: val } });
          render();
        }
      });
    }

    document.querySelectorAll('[data-budget-field]').forEach((inp) => {
      inp.addEventListener('change', (e) => {
        const key = inp.getAttribute('data-budget-field');
        const st = S.get();
        const val = st.budgetConfig.unit === 'RP' ? S.parseAmountId(e.target.value) : S.parseDecimal(e.target.value);
        S.save({
          ...st,
          budgetConfig: {
            ...st.budgetConfig,
            preset: 'CUSTOM',
            allocations: { ...st.budgetConfig.allocations, [key]: Math.max(0, val) }
          }
        });
        render();
      });
    });

    const accentPicker = document.getElementById('customAccentPicker');
    if (accentPicker) {
      accentPicker.addEventListener('input', (e) => {
        S.saveTheme({ accentHex: e.target.value });
        applyTheme();
      });
    }

    const importInput = document.getElementById('importJsonInput');
    if (importInput) importInput.addEventListener('change', handleImportJson);

    const settingsInstallBtn = document.getElementById('settingsInstallBtn');
    if (settingsInstallBtn) settingsInstallBtn.addEventListener('click', triggerInstallPrompt);

    const signInBtn = document.getElementById('btnCloudSignIn');
    if (signInBtn) {
      signInBtn.addEventListener('click', async () => {
        if (!window.NeracaKuCloud) return showToast('Modul cloud belum siap');
        try {
          await window.NeracaKuCloud.signInWithGoogle();
          showToast('Berhasil masuk dengan Google');
        } catch (err) {
          showToast(err && err.message ? err.message : 'Gagal masuk dengan Google');
        }
      });
    }

    const syncNowBtn = document.getElementById('btnCloudSyncNow');
    if (syncNowBtn) {
      syncNowBtn.addEventListener('click', async () => {
        if (!window.NeracaKuCloud) return;
        const res = await window.NeracaKuCloud.pushFullLocalState(S.get());
        if (!navigator.onLine) showToast('Offline — perubahan masuk antrean lokal');
        else if (res && res.ok) showToast(`Sinkronisasi selesai (${res.synced || 0} data)`);
        else showToast('Sebagian data tertunda, akan dicoba lagi');
      });
    }

    const signOutBtn = document.getElementById('btnCloudSignOut');
    if (signOutBtn) {
      signOutBtn.addEventListener('click', async () => {
        if (!window.NeracaKuCloud) return;
        await window.NeracaKuCloud.signOut();
        showToast('Keluar dari akun cloud');
      });
    }
  }

  // Natural Language Quick Parser
  function parseNaturalInput(text) {
    const clean = String(text || '').trim();
    if (!clean) return null;
    const m = clean.match(/(?:rp\s*)?(\d+(?:[.,]\d+)?\s*(?:juta|jt|ribu|rb|k|miliar|m)?)\b/i);
    if (!m) return null;
    const amount = S.parseAmountId(m[1]);
    if (amount <= 0) return null;
    const lower = clean.toLowerCase();
    let type = 'EXPENSE';
    let catId = 'cat_exp_lain';
    if (/(gaji|bonus|freelance|dapat|terima|pendapatan|hadiah|dividen|kupon|bunga)/.test(lower)) {
      type = 'INCOME';
      if (/gaji/.test(lower)) catId = 'cat_inc_gaji';
      else if (/bonus/.test(lower)) catId = 'cat_inc_bonus';
      else if (/freelance|proyek/.test(lower)) catId = 'cat_inc_freelance';
      else if (/dividen|kupon/.test(lower)) catId = 'cat_inc_dividen';
      else catId = 'cat_inc_lain';
    } else {
      if (/(makan|kopi|minum|bakso|nasi|sarapan|jajan|snack|resto|kafe)/.test(lower)) catId = 'cat_exp_makan';
      else if (/(bensin|bbm|gojek|grab|tol|parkir|kereta|mrt|ojol|transport)/.test(lower)) catId = 'cat_exp_transport';
      else if (/(stnk)/.test(lower)) catId = 'cat_exp_stnk';
      else if (/(pbb)/.test(lower)) catId = 'cat_exp_pbb';
      else if (/(asuransi|premi)/.test(lower)) catId = 'cat_exp_premi';
      else if (/(listrik|pln|air|pdam|wifi|internet|pulsa|paket|tagihan)/.test(lower)) catId = 'cat_exp_utilitas';
      else if (/(kos|kontrak|sewa|kpr)/.test(lower)) catId = 'cat_exp_kos';
      else if (/(belanja|indomaret|alfamart|supermarket|tokped|shopee|baju)/.test(lower)) catId = 'cat_exp_belanja';
      else if (/(obat|dokter|klinik|rs|apotek|vitamin|sehat)/.test(lower)) catId = 'cat_exp_sehat';
      else if (/(nonton|bioskop|game|netflix|spotify|hiburan)/.test(lower)) catId = 'cat_exp_hiburan';
    }
    const note = clean.replace(m[0], '').replace(/\s{2,}/g, ' ').trim() || (S.getCategory(catId)?.name || 'Transaksi');
    return { type, amount, catId, note };
  }

  // Transaction Modal (8 conditional types + locked Master ID + inline + Tambah baru)
  function openQuickAddModal(prefill = {}) {
    const st = S.get();
    const today = S.jakartaTodayIso();
    let pickedType = prefill.type || 'EXPENSE';

    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0;font-size:1.1rem">Tambah Transaksi</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button" aria-label="Tutup">✕</button>
      </div>
      <div class="field">
        <label for="nlInput">Input Cepat Bahasa Alami</label>
        <div class="row-gap" style="flex-wrap:nowrap">
          <input class="input" id="nlInput" placeholder="Contoh: makan siang 35rb atau gaji 8,5jt" />
          <button class="btn btn-surface btn-sm" id="nlParseBtn" type="button">Isi</button>
        </div>
      </div>
      <form id="txForm" class="form-grid">
        <div class="field span-full">
          <label for="txTypeSel">Jenis Transaksi</label>
          <select class="select" id="txTypeSel">
            ${Object.entries(S.TX_TYPE_META).map(([k, m]) => `<option value="${k}" ${pickedType === k ? 'selected' : ''}>${S.esc(m.label)}</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="txAmount" id="txAmountLbl">Nominal (Rp)</label>
          <input class="input tabular" id="txAmount" inputmode="numeric" placeholder="50.000" value="${prefill.amount ? prefill.amount.toLocaleString('id-ID') : ''}" required />
        </div>
        <div class="field">
          <label for="txDate">Tanggal</label>
          <input class="input" id="txDate" type="date" value="${prefill.date || today}" required />
        </div>

        <div class="field" id="txAccField">
          <div class="label-row">
            <label for="txAccount" id="txAccountLabel">Dari Akun</label>
            <button class="inline-add-link" id="btnInlineAddAcc" type="button">+ Tambah baru</button>
          </div>
          <select class="select" id="txAccount">${buildAccountOptions(prefill.accountId || 'acc_bca')}</select>
        </div>

        <div class="field hidden" id="txToAccField">
          <label for="txToAccount">Ke Akun</label>
          <select class="select" id="txToAccount">${buildAccountOptions(prefill.toAccountId || 'acc_seabank')}</select>
        </div>

        <div class="field" id="txCatField">
          <div class="label-row">
            <label for="txCategory">Kategori</label>
            <button class="inline-add-link" id="btnInlineAddCat" type="button">+ Tambah baru</button>
          </div>
          <select class="select" id="txCategory">${buildCategoryOptions(pickedType === 'INCOME' ? 'INCOME' : 'EXPENSE', prefill.categoryId || '')}</select>
        </div>

        <div class="field hidden" id="txGoalField">
          <label for="txGoal">Target Tabungan</label>
          <select class="select" id="txGoal">
            ${st.goals.filter((g) => g.status !== 'REALIZED').map((g) => `<option value="${S.esc(g.id)}" ${prefill.goalId === g.id ? 'selected' : ''}>${S.esc(g.name)}</option>`).join('') || '<option value="">Belum ada target aktif</option>'}
          </select>
        </div>

        <div class="field hidden" id="txTradeDirField">
          <label for="txTradeDir">Arah Transaksi Investasi</label>
          <select class="select" id="txTradeDir">
            <option value="BUY">Beli Aset Investasi</option>
            <option value="SELL">Jual Aset Investasi</option>
          </select>
        </div>

        <div class="field hidden" id="txDebtField">
          <label for="txDebt">Utang / Pinjaman Tujuan</label>
          <select class="select" id="txDebt">
            ${st.debts.map((d) => `<option value="${S.esc(d.id)}">${S.esc(d.name)} (Sisa ${S.formatRpRaw(d.balance)})</option>`).join('')}
            ${st.accounts.filter((a) => a.group === 'LIABILITY_CARD').map((a) => `<option value="card:${S.esc(a.id)}">${S.esc(a.name)} (PayLater/CC)</option>`).join('')}
          </select>
        </div>

        <div class="field hidden" id="txFeeField">
          <label for="txFee">Bunga / Biaya Admin (Rp)</label>
          <input class="input tabular" id="txFee" inputmode="numeric" value="0" />
        </div>

        <div class="field hidden" id="txRecvDirField">
          <label for="txRecvDir">Status Talangan / Piutang</label>
          <select class="select" id="txRecvDir">
            <option value="LEND">Memberi Talangan / Piutang</option>
            <option value="COLLECT">Terima Pengembalian Piutang</option>
          </select>
        </div>

        <div id="inlineAddSlot" class="span-full hidden"></div>

        <div class="field span-full">
          <label for="txNote">Catatan</label>
          <input class="input" id="txNote" placeholder="Contoh: Kopi & roti pagi" value="${S.esc(prefill.note || '')}" />
        </div>

        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Transaksi</button>
      </form>
    `, (sheet) => {
      const typeSel = sheet.querySelector('#txTypeSel');
      const accLbl = sheet.querySelector('#txAccountLabel');
      const amtLbl = sheet.querySelector('#txAmountLbl');
      const catF = sheet.querySelector('#txCatField');
      const toAccF = sheet.querySelector('#txToAccField');
      const goalF = sheet.querySelector('#txGoalField');
      const tradeF = sheet.querySelector('#txTradeDirField');
      const debtF = sheet.querySelector('#txDebtField');
      const feeF = sheet.querySelector('#txFeeField');
      const recvF = sheet.querySelector('#txRecvDirField');
      const inlineSlot = sheet.querySelector('#inlineAddSlot');

      const syncUi = () => {
        pickedType = typeSel.value;
        catF.classList.add('hidden');
        toAccF.classList.add('hidden');
        goalF.classList.add('hidden');
        tradeF.classList.add('hidden');
        debtF.classList.add('hidden');
        feeF.classList.add('hidden');
        recvF.classList.add('hidden');
        amtLbl.textContent = 'Nominal (Rp)';

        if (pickedType === 'INCOME') {
          accLbl.textContent = 'Ke Akun';
          catF.classList.remove('hidden');
          sheet.querySelector('#txCategory').innerHTML = buildCategoryOptions('INCOME', prefill.categoryId || '');
        } else if (pickedType === 'EXPENSE') {
          accLbl.textContent = 'Dari Akun (pilih PayLater/CC jika utang)';
          catF.classList.remove('hidden');
          sheet.querySelector('#txCategory').innerHTML = buildCategoryOptions('EXPENSE', prefill.categoryId || '');
        } else if (pickedType === 'TRANSFER') {
          accLbl.textContent = 'Dari Akun';
          toAccF.classList.remove('hidden');
        } else if (pickedType === 'GOAL_DEPOSIT') {
          accLbl.textContent = 'Dari Akun';
          goalF.classList.remove('hidden');
        } else if (pickedType === 'GOAL_WITHDRAW') {
          accLbl.textContent = 'Target Sumber';
          toAccF.classList.remove('hidden');
          goalF.classList.remove('hidden');
        } else if (pickedType === 'INVEST_TRADE') {
          accLbl.textContent = 'Rekening RDN / Sumber Kas';
          tradeF.classList.remove('hidden');
        } else if (pickedType === 'DEBT_PAYMENT') {
          accLbl.textContent = 'Dari Akun';
          amtLbl.textContent = 'Bayar Pokok (Rp)';
          debtF.classList.remove('hidden');
          feeF.classList.remove('hidden');
        } else if (pickedType === 'RECEIVABLE') {
          accLbl.textContent = 'Rekening Kas / Bank';
          recvF.classList.remove('hidden');
        }
      };

      typeSel.addEventListener('change', syncUi);
      syncUi();

      // Inline + Tambah baru (Master Akun anti-duplikat case-insensitive)
      sheet.querySelector('#btnInlineAddAcc').addEventListener('click', () => {
        inlineSlot.classList.remove('hidden');
        inlineSlot.innerHTML = `
          <div class="inline-add-box">
            <strong class="small">Tambah Master Akun Baru</strong>
            <div class="form-grid">
              <input class="input" id="inAccName" placeholder="Nama akun (mis. Bank Permata)" />
              <select class="select" id="inAccGroup">
                ${Object.entries(S.ACCOUNT_GROUP_META).map(([k, m]) => `<option value="${k}">${S.esc(m.label)}</option>`).join('')}
              </select>
            </div>
            <div class="row-gap">
              <button class="btn btn-lime btn-xs" id="inAccSave" type="button">Simpan Akun</button>
              <button class="btn btn-surface btn-xs" id="inAccCancel" type="button">Batal</button>
            </div>
          </div>
        `;
        inlineSlot.querySelector('#inAccCancel').addEventListener('click', () => inlineSlot.classList.add('hidden'));
        inlineSlot.querySelector('#inAccSave').addEventListener('click', () => {
          const name = inlineSlot.querySelector('#inAccName').value.trim();
          const group = inlineSlot.querySelector('#inAccGroup').value;
          if (!name) return showToast('Nama akun wajib diisi');
          const cur = S.get();
          if (cur.accounts.some((a) => a.name.toLowerCase() === name.toLowerCase())) {
            return showToast('Nama akun sudah ada (duplikat)');
          }
          const newAcc = { id: S.uid('acc'), name, group, openingBalance: 0, active: true };
          S.save({ ...cur, isDemo: false, accounts: [...cur.accounts, newAcc] });
          sheet.querySelector('#txAccount').innerHTML = buildAccountOptions(newAcc.id);
          sheet.querySelector('#txToAccount').innerHTML = buildAccountOptions(sheet.querySelector('#txToAccount').value);
          inlineSlot.classList.add('hidden');
          showToast(`Akun "${name}" ditambahkan`);
        });
      });

      // Inline + Tambah baru (Master Kategori anti-duplikat case-insensitive)
      sheet.querySelector('#btnInlineAddCat').addEventListener('click', () => {
        const kind = pickedType === 'INCOME' ? 'INCOME' : 'EXPENSE';
        inlineSlot.classList.remove('hidden');
        inlineSlot.innerHTML = `
          <div class="inline-add-box">
            <strong class="small">Tambah Kategori ${kind === 'INCOME' ? 'Pemasukan' : 'Pengeluaran'}</strong>
            <div class="form-grid">
              <input class="input" id="inCatName" placeholder="Nama kategori baru" />
              <select class="select" id="inCatBucket">
                ${kind === 'INCOME'
                  ? '<option value="AKTIF">Pendapatan Aktif</option><option value="PASIF">Pendapatan Pasif</option>'
                  : '<option value="TETAP">Kebutuhan Tetap</option><option value="VARIABEL">Kebutuhan Variabel</option><option value="DISKRESIONER">Diskresioner</option>'}
              </select>
            </div>
            <div class="row-gap">
              <button class="btn btn-lime btn-xs" id="inCatSave" type="button">Simpan Kategori</button>
              <button class="btn btn-surface btn-xs" id="inCatCancel" type="button">Batal</button>
            </div>
          </div>
        `;
        inlineSlot.querySelector('#inCatCancel').addEventListener('click', () => inlineSlot.classList.add('hidden'));
        inlineSlot.querySelector('#inCatSave').addEventListener('click', () => {
          const name = inlineSlot.querySelector('#inCatName').value.trim();
          const bucket = inlineSlot.querySelector('#inCatBucket').value;
          if (!name) return showToast('Nama kategori wajib diisi');
          const cur = S.get();
          if (cur.categories.some((c) => c.kind === kind && c.name.toLowerCase() === name.toLowerCase())) {
            return showToast('Kategori sudah ada (duplikat)');
          }
          const newCat = { id: S.uid('cat'), name, kind, bucket };
          S.save({ ...cur, isDemo: false, categories: [...cur.categories, newCat] });
          sheet.querySelector('#txCategory').innerHTML = buildCategoryOptions(kind, newCat.id);
          inlineSlot.classList.add('hidden');
          showToast(`Kategori "${name}" ditambahkan`);
        });
      });

      sheet.querySelector('#nlParseBtn').addEventListener('click', () => {
        const parsed = parseNaturalInput(sheet.querySelector('#nlInput').value);
        if (!parsed) return showToast('Tulis nominal dulu, misal: kopi 25rb');
        typeSel.value = parsed.type;
        syncUi();
        sheet.querySelector('#txAmount').value = parsed.amount.toLocaleString('id-ID');
        sheet.querySelector('#txCategory').value = parsed.catId;
        sheet.querySelector('#txNote').value = parsed.note;
        showToast('Berhasil diisi otomatis!');
      });

      sheet.querySelector('#txForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const cur = S.get();
        const amount = S.parseAmountId(sheet.querySelector('#txAmount').value);
        if (amount <= 0) return showToast('Nominal harus lebih dari Rp0');
        const date = sheet.querySelector('#txDate').value || today;
        const accountId = sheet.querySelector('#txAccount').value;
        const toAccountId = ['TRANSFER', 'GOAL_WITHDRAW'].includes(pickedType) ? sheet.querySelector('#txToAccount').value : null;
        if (pickedType === 'TRANSFER' && accountId === toAccountId) return showToast('Akun tujuan harus berbeda');
        const goalId = ['GOAL_DEPOSIT', 'GOAL_WITHDRAW'].includes(pickedType) ? sheet.querySelector('#txGoal').value : null;
        const categoryId = ['INCOME', 'EXPENSE'].includes(pickedType) ? sheet.querySelector('#txCategory').value : null;
        const category = categoryId ? (S.getCategory(categoryId)?.name || 'Lainnya') : S.TX_TYPE_META[pickedType].short;
        const note = sheet.querySelector('#txNote').value.trim() || category;

        const newTx = { id: S.uid('tx'), date, type: pickedType, amount, categoryId, category, note, accountId, toAccountId, goalId };
        let goals = cur.goals;
        let debts = cur.debts;

        if (pickedType === 'GOAL_DEPOSIT' && goalId) {
          goals = cur.goals.map((g) => g.id === goalId ? { ...g, saved: g.saved + amount } : g);
        } else if (pickedType === 'GOAL_WITHDRAW' && goalId) {
          goals = cur.goals.map((g) => g.id === goalId ? { ...g, saved: Math.max(0, g.saved - amount) } : g);
        } else if (pickedType === 'INVEST_TRADE') {
          newTx.tradeDirection = sheet.querySelector('#txTradeDir').value;
        } else if (pickedType === 'DEBT_PAYMENT') {
          const feeAmount = S.parseAmountId(sheet.querySelector('#txFee').value);
          newTx.principalAmount = amount;
          newTx.feeAmount = feeAmount;
          const targetVal = sheet.querySelector('#txDebt').value;
          if (targetVal.startsWith('card:')) {
            newTx.toAccountId = targetVal.slice(5);
          } else {
            newTx.debtId = targetVal;
            debts = cur.debts.map((d) => d.id === targetVal ? { ...d, balance: Math.max(0, d.balance - amount) } : d);
          }
        } else if (pickedType === 'RECEIVABLE') {
          newTx.receivableDirection = sheet.querySelector('#txRecvDir').value;
        }

        S.save({ ...cur, isDemo: false, goals, debts, transactions: [newTx, ...cur.transactions].sort((a, b) => b.date.localeCompare(a.date)) });
        queueCloud({ collection: 'transactions', id: newTx.id, action: 'upsert', data: newTx });
        selectedMonth = date.slice(0, 7);
        selectedChartMonth = selectedMonth;
        closeModal();
        render();
        showToast('Transaksi tersimpan');
      });
    });
  }

  // Account Running-Balance Ledger Modal
  function openAccountLedgerModal(accId) {
    const ledger = S.getAccountLedger(accId);
    if (!ledger.account) return;
    const isLiab = ledger.account.group === 'LIABILITY_CARD';
    openModal(`
      <div class="row-between">
        <div>
          <h2 class="section-title" style="margin:0;font-size:1.08rem">Buku Besar: ${S.esc(ledger.account.name)}</h2>
          <div class="muted small tabular">Saldo Awal: ${S.formatRp(ledger.account.openingBalance)} • Saldo Akhir: <strong>${S.formatRp(ledger.endingBalance)}</strong></div>
        </div>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <div class="table-scroll">
        <table class="ledger-table">
          <thead>
            <tr>
              <th>Tanggal</th>
              <th>Keterangan</th>
              <th class="num">${isLiab ? 'Perubahan Utang' : 'Mutasi'}</th>
              <th class="num">Saldo Berjalan</th>
            </tr>
          </thead>
          <tbody>
            ${ledger.rows.length ? ledger.rows.map((r) => `
              <tr>
                <td class="tabular" style="white-space:nowrap">${S.esc(S.formatDateShortId(r.tx.date))}</td>
                <td><strong>${S.esc(r.tx.note || r.tx.category)}</strong><div class="small muted">${S.esc(S.TX_TYPE_META[r.tx.type]?.short || r.tx.type)}</div></td>
                <td class="num tabular ${r.delta >= 0 ? (isLiab ? 'text-coral' : 'text-lime') : (isLiab ? 'text-lime' : 'text-coral')}">${r.delta >= 0 ? '+' : ''}${S.formatRp(r.delta)}</td>
                <td class="num tabular"><strong>${S.formatRp(r.runningBalance)}</strong></td>
              </tr>
            `).join('') : '<tr><td colspan="4" class="muted" style="text-align:center;padding:20px">Belum ada transaksi pada akun ini.</td></tr>'}
          </tbody>
        </table>
      </div>
    `, null, true);
  }

  // Add / Edit Master Account Modal
  function openAccountModal(editId = null) {
    const cur = S.get();
    const existing = editId ? cur.accounts.find((a) => a.id === editId) : null;
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">${existing ? 'Edit Rekening' : 'Tambah Rekening / Akun'}</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="accModalForm" class="form-grid">
        <div class="field span-full">
          <label for="accName">Nama Akun</label>
          <input class="input" id="accName" required value="${S.esc(existing?.name || '')}" placeholder="Contoh: Bank Permata" />
        </div>
        <div class="field">
          <label for="accGroup">Kelompok</label>
          <select class="select" id="accGroup">
            ${Object.entries(S.ACCOUNT_GROUP_META).map(([k, m]) => `<option value="${k}" ${(existing?.group || 'BANK') === k ? 'selected' : ''}>${S.esc(m.label)}</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="accOpen">Saldo Awal (Rp)</label>
          <input class="input tabular" id="accOpen" inputmode="numeric" value="${existing ? Math.round(existing.openingBalance).toLocaleString('id-ID') : '0'}" />
        </div>
        <label class="toggle-row span-full">
          <span>Akun Aktif (tampil di pilihan transaksi)</span>
          <input type="checkbox" id="accActive" ${existing ? (existing.active ? 'checked' : '') : 'checked'} />
        </label>
        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Akun</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#accModalForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const name = sheet.querySelector('#accName').value.trim();
        const group = sheet.querySelector('#accGroup').value;
        const openingBalance = S.parseAmountId(sheet.querySelector('#accOpen').value);
        const active = sheet.querySelector('#accActive').checked;
        if (!name) return showToast('Nama akun wajib diisi');
        const st = S.get();
        if (st.accounts.some((a) => a.id !== editId && a.name.toLowerCase() === name.toLowerCase())) {
          return showToast('Nama akun sudah terdaftar (duplikat)');
        }
        const saved = existing
          ? { ...existing, name, group, openingBalance, active }
          : { id: S.uid('acc'), name, group, openingBalance, active };
        const accounts = existing
          ? st.accounts.map((a) => a.id === editId ? saved : a)
          : [...st.accounts, saved];
        S.save({ ...st, isDemo: false, accounts });
        queueCloud({ collection: 'accounts', id: saved.id, action: 'upsert', data: { name, kind: group === 'RDN' ? 'INVESTASI' : 'KAS', openingBalance } });
        closeModal(); render(); showToast('Rekening disimpan');
      });
    });
  }

  // Goal Add / Top-up / Realize
  function openAddGoalModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Pos Tabungan / Piutang Baru</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="goalForm" class="form-grid">
        <div class="field span-full">
          <label for="gName">Nama Pos</label>
          <input class="input" id="gName" placeholder="Contoh: Dana Darurat / DP Rumah" required />
        </div>
        <div class="field">
          <label for="gKind">Jenis Pos</label>
          <select class="select" id="gKind">
            <option value="EMERGENCY">Dana Darurat (3–12× Pengeluaran)</option>
            <option value="SINKING_TARGET">Target / Sinking Fund</option>
            <option value="OTHER_RECEIVABLE">Pos Lainnya / Piutang</option>
          </select>
        </div>
        <div class="field">
          <label for="gStorage">Rekening Penyimpanan</label>
          <select class="select" id="gStorage">${buildAccountOptions('acc_seabank', ['CASH', 'BANK', 'EWALLET', 'RDN'])}</select>
        </div>
        <div class="field">
          <label for="gTarget">Target (Rp)</label>
          <input class="input tabular" id="gTarget" inputmode="numeric" required />
        </div>
        <div class="field">
          <label for="gSaved">Sudah Terkumpul (Rp)</label>
          <input class="input tabular" id="gSaved" inputmode="numeric" value="0" />
        </div>
        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Pos</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#goalForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const name = sheet.querySelector('#gName').value.trim();
        const kind = sheet.querySelector('#gKind').value;
        const storageAccountId = sheet.querySelector('#gStorage').value;
        const target = S.parseAmountId(sheet.querySelector('#gTarget').value);
        const saved = S.parseAmountId(sheet.querySelector('#gSaved').value);
        if (!name || target <= 0) return showToast('Nama dan target wajib diisi');
        const st = S.get();
        const newGoal = { id: S.uid('goal'), name, kind, storageAccountId, target, saved, status: 'ACTIVE' };
        S.save({ ...st, isDemo: false, goals: [...st.goals, newGoal] });
        queueCloud({ collection: 'goals', id: newGoal.id, action: 'upsert', data: newGoal });
        closeModal(); render(); showToast('Pos tabungan ditambahkan');
      });
    });
  }

  function openRealizeGoalModal(goalId) {
    const st = S.get();
    const goal = st.goals.find((g) => g.id === goalId);
    if (!goal) return;
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Realisasi: ${S.esc(goal.name)}</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <p class="muted small">Saldo terkumpul: <strong class="tabular">${S.formatRp(goal.saved)}</strong>. Pilih perlakuan akuntansi:</p>
      <form id="realizeForm" class="form-grid">
        <div class="field span-full">
          <label for="rMode">Mode Realisasi</label>
          <select class="select" id="rMode">
            <option value="CAPITALIZE">Kapitalisasi jadi Aset Tetap (Kekayaan bersih tetap stabil)</option>
            <option value="CONSUME">Konsumsi (Dicatat sebagai pengeluaran)</option>
          </select>
        </div>
        <button class="btn btn-lime btn-block span-full" type="submit">Proses Realisasi</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#realizeForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const mode = sheet.querySelector('#rMode').value;
        const cur = S.get();
        const goals = cur.goals.map((g) => g.id === goalId ? { ...g, status: 'REALIZED', realizeMode: mode } : g);
        const fixedAssets = mode === 'CAPITALIZE'
          ? [...cur.fixedAssets, { id: S.uid('fa'), name: goal.name, value: goal.saved, acquiredDate: S.jakartaTodayIso() }]
          : cur.fixedAssets;
        const transactions = mode === 'CONSUME'
          ? [{
              id: S.uid('tx'),
              date: S.jakartaTodayIso(),
              type: 'EXPENSE',
              amount: goal.saved,
              categoryId: 'cat_exp_lain',
              category: 'Realisasi Target',
              note: `Realisasi Konsumsi: ${goal.name}`,
              accountId: goal.storageAccountId || 'acc_bca',
              toAccountId: null
            }, ...cur.transactions]
          : cur.transactions;
        S.save({ ...cur, isDemo: false, goals, fixedAssets, transactions });
        closeModal(); render();
        showToast(mode === 'CAPITALIZE' ? 'Dipindahkan ke Aset Tetap di Neraca' : 'Dicatat sebagai pengeluaran konsumsi');
      });
    });
  }

  // Multi-Instrument Investment Modal
  function openInvestmentModal(editId = null) {
    const st = S.get();
    const ex = editId ? st.investments.find((i) => i.id === editId) : null;
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">${ex ? 'Edit Aset Investasi' : 'Tambah Aset Investasi'}</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="invForm" class="form-grid">
        <div class="field span-full">
          <label for="invClass">Kelas Instrumen</label>
          <select class="select" id="invClass">
            ${Object.entries(S.INSTRUMENT_META).map(([k, m]) => `<option value="${k}" ${(ex?.instrument || 'REKSADANA') === k ? 'selected' : ''}>${S.esc(m.label)}</option>`).join('')}
          </select>
        </div>
        <div class="field span-full">
          <label for="invName">Nama Aset / Produk</label>
          <input class="input" id="invName" required value="${S.esc(ex?.name || '')}" placeholder="Contoh: Sucorinvest Money Market / ORI027 / BBCA" />
        </div>
        <div class="field">
          <label for="invPlatform">Platform / Bank</label>
          <input class="input" id="invPlatform" value="${S.esc(ex?.platform || '')}" placeholder="Bibit / Stockbit / Pluang / SeaBank" />
        </div>
        <div class="field">
          <label for="invTargetW">Target Rebalancing (%)</label>
          <input class="input tabular" id="invTargetW" inputmode="decimal" value="${ex?.targetWeightPct ?? 10}" />
        </div>
        <div id="invDynamicFields" class="span-full form-grid"></div>
        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Instrumen</button>
      </form>
    `, (sheet) => {
      const clsSel = sheet.querySelector('#invClass');
      const dyn = sheet.querySelector('#invDynamicFields');
      const renderFields = () => {
        const cls = clsSel.value;
        if (cls === 'REKSADANA') {
          dyn.innerHTML = `
            <div class="field"><label for="fSub">Jenis Reksa Dana</label><select class="select" id="fSub"><option>Pasar Uang</option><option>Pendapatan Tetap</option><option>Campuran</option><option>Saham</option></select></div>
            <div class="field"><label for="fUnits">Jumlah Unit</label><input class="input tabular" id="fUnits" inputmode="decimal" value="${ex?.units ?? 0}" /></div>
            <div class="field"><label for="fAvg">NAB Beli Rata-Rata</label><input class="input tabular" id="fAvg" inputmode="decimal" value="${ex?.avgBuyPrice ?? 0}" /></div>
            <div class="field"><label for="fCur">NAB Terkini</label><input class="input tabular" id="fCur" inputmode="decimal" value="${ex?.currentPrice ?? 0}" /></div>
            <div class="field span-full"><label for="fYield">Estimasi Imbal Hasil / thn (%)</label><input class="input tabular" id="fYield" inputmode="decimal" value="${ex?.annualYieldPct ?? 5}" /></div>
          `;
        } else if (cls === 'OBLIGASI') {
          dyn.innerHTML = `
            <div class="field"><label for="fSub">Seri / Jenis</label><select class="select" id="fSub"><option>ORI</option><option>SBR</option><option>SR</option><option>ST</option><option>FR</option><option>Korporasi</option></select></div>
            <div class="field"><label for="fPrinc">Pokok (Rp)</label><input class="input tabular" id="fPrinc" inputmode="numeric" value="${ex?.principal ?? 0}" /></div>
            <div class="field"><label for="fCoup">Kupon / thn (%)</label><input class="input tabular" id="fCoup" inputmode="decimal" value="${ex?.couponRatePct ?? 6.5}" /></div>
            <div class="field"><label for="fMat">Jatuh Tempo</label><input class="input" id="fMat" type="date" value="${ex?.maturityDate || S.jakartaTodayIso()}" /></div>
            <label class="toggle-row span-full"><span>Potong estimasi pajak final 10%</span><input type="checkbox" id="fTax" ${ex ? (ex.taxEnabled ? 'checked' : '') : 'checked'} /></label>
          `;
        } else if (cls === 'SAHAM') {
          dyn.innerHTML = `
            <div class="field"><label for="fTicker">Ticker</label><input class="input" id="fTicker" value="${S.esc(ex?.ticker || '')}" placeholder="BBCA / AAPL" /></div>
            <div class="field"><label for="fCurr">Mata Uang</label><select class="select" id="fCurr"><option value="IDR" ${(ex?.currency || 'IDR') === 'IDR' ? 'selected' : ''}>IDR (BEI - Lot)</option><option value="USD" ${ex?.currency === 'USD' ? 'selected' : ''}>USD (AS - Fractional)</option></select></div>
            <div class="field"><label for="fQty">Jumlah Lot / Lembar</label><input class="input tabular" id="fQty" inputmode="decimal" value="${ex?.qty ?? 0}" /></div>
            <div class="field"><label for="fAvg">Harga Beli Rata-Rata</label><input class="input tabular" id="fAvg" inputmode="decimal" value="${ex?.avgBuyPrice ?? 0}" /></div>
            <div class="field"><label for="fCur">Harga Pasar Terkini</label><input class="input tabular" id="fCur" inputmode="decimal" value="${ex?.currentPrice ?? 0}" /></div>
            <div class="field"><label for="fDiv">Dividen / Lembar / thn</label><input class="input tabular" id="fDiv" inputmode="decimal" value="${ex?.annualDividendPerShare ?? 0}" /></div>
          `;
        } else if (cls === 'DEPOSITO') {
          dyn.innerHTML = `
            <div class="field"><label for="fPrinc">Pokok Deposito (Rp)</label><input class="input tabular" id="fPrinc" inputmode="numeric" value="${ex?.principal ?? 0}" /></div>
            <div class="field"><label for="fRate">Bunga / thn (%)</label><input class="input tabular" id="fRate" inputmode="decimal" value="${ex?.ratePct ?? 5}" /></div>
            <div class="field"><label for="fTenor">Tenor (bulan)</label><input class="input tabular" id="fTenor" inputmode="numeric" value="${ex?.tenorMonths ?? 3}" /></div>
            <div class="field"><label for="fMat">Jatuh Tempo</label><input class="input" id="fMat" type="date" value="${ex?.maturityDate || S.jakartaTodayIso()}" /></div>
            <label class="toggle-row span-full"><span>Potong estimasi pajak final 20%</span><input type="checkbox" id="fTax" ${ex ? (ex.taxEnabled ? 'checked' : '') : 'checked'} /></label>
          `;
        } else if (cls === 'EMAS') {
          dyn.innerHTML = `
            <div class="field"><label for="fGrams">Berat (gram)</label><input class="input tabular" id="fGrams" inputmode="decimal" value="${ex?.grams ?? 0}" /></div>
            <div class="field"><label for="fBuy">Harga Beli / gram (Rp)</label><input class="input tabular" id="fBuy" inputmode="numeric" value="${ex?.buyPricePerGram ?? 0}" /></div>
            <div class="field span-full"><label for="fSell">Harga Buyback Terkini / gram (Rp)</label><input class="input tabular" id="fSell" inputmode="numeric" value="${ex?.buybackPricePerGram ?? 0}" /></div>
          `;
        } else {
          dyn.innerHTML = `
            <div class="field"><label for="fSub">Kategori</label><select class="select" id="fSub"><option>Kripto</option><option>JHT / DPLK</option><option>Nilai Tunai Asuransi</option><option>Properti Investasi</option></select></div>
            <div class="field"><label for="fQty">Kuantitas</label><input class="input tabular" id="fQty" inputmode="decimal" value="${ex?.qty ?? 1}" /></div>
            <div class="field"><label for="fCost">Modal Pokok (Rp)</label><input class="input tabular" id="fCost" inputmode="numeric" value="${ex?.costBasis ?? 0}" /></div>
            <div class="field"><label for="fMkt">Nilai Pasar Terkini (Rp)</label><input class="input tabular" id="fMkt" inputmode="numeric" value="${ex?.marketValue ?? 0}" /></div>
          `;
        }
      };
      clsSel.addEventListener('change', renderFields);
      renderFields();

      sheet.querySelector('#invForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const cls = clsSel.value;
        const base = {
          id: ex?.id || S.uid('inv'),
          instrument: cls,
          name: sheet.querySelector('#invName').value.trim(),
          platform: sheet.querySelector('#invPlatform').value.trim(),
          targetWeightPct: S.parseDecimal(sheet.querySelector('#invTargetW').value)
        };
        if (cls === 'REKSADANA') {
          Object.assign(base, {
            subType: sheet.querySelector('#fSub').value,
            units: S.parseDecimal(sheet.querySelector('#fUnits').value),
            avgBuyPrice: S.parseDecimal(sheet.querySelector('#fAvg').value),
            currentPrice: S.parseDecimal(sheet.querySelector('#fCur').value),
            annualYieldPct: S.parseDecimal(sheet.querySelector('#fYield').value),
            currency: 'IDR', fxRate: 1
          });
        } else if (cls === 'OBLIGASI') {
          Object.assign(base, {
            subType: sheet.querySelector('#fSub').value,
            principal: S.parseAmountId(sheet.querySelector('#fPrinc').value),
            couponRatePct: S.parseDecimal(sheet.querySelector('#fCoup').value),
            maturityDate: sheet.querySelector('#fMat').value,
            taxEnabled: sheet.querySelector('#fTax').checked
          });
        } else if (cls === 'SAHAM') {
          const curr = sheet.querySelector('#fCurr').value;
          Object.assign(base, {
            ticker: sheet.querySelector('#fTicker').value.trim().toUpperCase(),
            currency: curr,
            isLot: curr === 'IDR',
            fxRate: curr === 'USD' ? S.get().usdToIdrRate : 1,
            qty: S.parseDecimal(sheet.querySelector('#fQty').value),
            avgBuyPrice: S.parseDecimal(sheet.querySelector('#fAvg').value),
            currentPrice: S.parseDecimal(sheet.querySelector('#fCur').value),
            annualDividendPerShare: S.parseDecimal(sheet.querySelector('#fDiv').value)
          });
        } else if (cls === 'DEPOSITO') {
          Object.assign(base, {
            principal: S.parseAmountId(sheet.querySelector('#fPrinc').value),
            ratePct: S.parseDecimal(sheet.querySelector('#fRate').value),
            tenorMonths: parseInt(sheet.querySelector('#fTenor').value, 10) || 3,
            maturityDate: sheet.querySelector('#fMat').value,
            taxEnabled: sheet.querySelector('#fTax').checked
          });
        } else if (cls === 'EMAS') {
          Object.assign(base, {
            grams: S.parseDecimal(sheet.querySelector('#fGrams').value),
            buyPricePerGram: S.parseAmountId(sheet.querySelector('#fBuy').value),
            buybackPricePerGram: S.parseAmountId(sheet.querySelector('#fSell').value)
          });
        } else {
          Object.assign(base, {
            subType: sheet.querySelector('#fSub').value,
            qty: S.parseDecimal(sheet.querySelector('#fQty').value),
            costBasis: S.parseAmountId(sheet.querySelector('#fCost').value),
            marketValue: S.parseAmountId(sheet.querySelector('#fMkt').value)
          });
        }
        const cur = S.get();
        const investments = ex ? cur.investments.map((i) => i.id === ex.id ? base : i) : [...cur.investments, base];
        S.save({ ...cur, isDemo: false, investments });
        closeModal(); render(); showToast('Aset investasi disimpan');
      });
    });
  }

  // Recurring & Annual Sinking Fund Modals
  function openAddRecurringModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Tambah Rutin Bulanan</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="recForm" class="form-grid">
        <div class="field span-full"><label for="recTitle">Nama Transaksi Rutin</label><input class="input" id="recTitle" placeholder="Contoh: Gaji / Kos / Internet" required /></div>
        <div class="field"><label for="recType">Jenis</label><select class="select" id="recType"><option value="EXPENSE">Pengeluaran</option><option value="INCOME">Pemasukan</option></select></div>
        <div class="field"><label for="recAmt">Nominal (Rp)</label><input class="input tabular" id="recAmt" inputmode="numeric" required /></div>
        <div class="field"><label for="recAcc">Akun</label><select class="select" id="recAcc">${buildAccountOptions('acc_bca')}</select></div>
        <div class="field"><label for="recCat">Kategori</label><select class="select" id="recCat">${buildCategoryOptions('EXPENSE')}</select></div>
        <div class="field"><label for="recDay">Tanggal Generate (1–28)</label><input class="input tabular" id="recDay" type="number" min="1" max="28" value="1" required /></div>
        <div class="field"><label for="recEnd">Sampai bulan (opsional)</label><input class="input" id="recEnd" type="month" /></div>
        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Jadwal Rutin</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#recType').addEventListener('change', (e) => {
        sheet.querySelector('#recCat').innerHTML = buildCategoryOptions(e.target.value);
      });
      sheet.querySelector('#recForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const rule = {
          id: S.uid('rec'),
          title: sheet.querySelector('#recTitle').value.trim(),
          type: sheet.querySelector('#recType').value,
          amount: S.parseAmountId(sheet.querySelector('#recAmt').value),
          accountId: sheet.querySelector('#recAcc').value,
          categoryId: sheet.querySelector('#recCat').value,
          dayOfMonth: Math.min(28, Math.max(1, parseInt(sheet.querySelector('#recDay').value, 10) || 1)),
          endMonth: sheet.querySelector('#recEnd').value || '',
          active: true
        };
        const cur = S.get();
        S.save({ ...cur, isDemo: false, recurringRules: [...cur.recurringRules, rule] });
        S.autoGenerateRecurringForMonth(S.currentMonthKey());
        closeModal(); render(); showToast('Jadwal rutin disimpan');
      });
    });
  }

  function openAddAnnualModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Tambah Tagihan Tahunan</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="annForm" class="form-grid">
        <div class="field span-full"><label for="annName">Nama Tagihan (pisahkan Pajak STNK vs Premi Asuransi)</label><input class="input" id="annName" placeholder="Contoh: Pajak Tahunan (STNK) / PBB / Premi Asuransi" required /></div>
        <div class="field"><label for="annAmt">Nominal Tahunan (Rp)</label><input class="input tabular" id="annAmt" inputmode="numeric" required /></div>
        <div class="field"><label for="annDue">Tanggal Jatuh Tempo</label><input class="input" id="annDue" type="date" value="${S.jakartaTodayIso()}" required /></div>
        <div class="field"><label for="annCat">Kategori</label><select class="select" id="annCat">${buildCategoryOptions('EXPENSE', 'cat_exp_stnk')}</select></div>
        <div class="field"><label for="annAcc">Rekening Pembayaran</label><select class="select" id="annAcc">${buildAccountOptions('acc_bca', ['CASH', 'BANK', 'EWALLET'])}</select></div>
        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Sinking Fund Tahunan</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#annForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const bill = {
          id: S.uid('ann'),
          name: sheet.querySelector('#annName').value.trim(),
          annualAmount: S.parseAmountId(sheet.querySelector('#annAmt').value),
          dueDate: sheet.querySelector('#annDue').value,
          categoryId: sheet.querySelector('#annCat').value,
          accountId: sheet.querySelector('#annAcc').value
        };
        const cur = S.get();
        S.save({ ...cur, isDemo: false, annualBills: [...cur.annualBills, bill] });
        closeModal(); render(); showToast('Tagihan tahunan ditambahkan');
      });
    });
  }

  function openAddDebtModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Tambah Utang / Pinjaman</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="debtForm" class="form-grid">
        <div class="field span-full"><label for="dName">Nama Pinjaman / KPR / Cicilan</label><input class="input" id="dName" required /></div>
        <div class="field"><label for="dBal">Sisa Pokok (Rp)</label><input class="input tabular" id="dBal" inputmode="numeric" required /></div>
        <div class="field"><label for="dDue">Cicilan Wajib / Bulan (Rp)</label><input class="input tabular" id="dDue" inputmode="numeric" required /></div>
        <div class="field span-full"><label for="dRate">Bunga / thn (%)</label><input class="input tabular" id="dRate" inputmode="decimal" value="0" /></div>
        <button class="btn btn-lime btn-block span-full" type="submit">Simpan Utang</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#debtForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const debt = {
          id: S.uid('debt'),
          name: sheet.querySelector('#dName').value.trim(),
          balance: S.parseAmountId(sheet.querySelector('#dBal').value),
          monthlyDue: S.parseAmountId(sheet.querySelector('#dDue').value),
          interestRate: S.parseDecimal(sheet.querySelector('#dRate').value)
        };
        const cur = S.get();
        S.save({ ...cur, isDemo: false, debts: [...cur.debts, debt] });
        queueCloud({ collection: 'debts', id: debt.id, action: 'upsert', data: debt });
        closeModal(); render(); showToast('Utang ditambahkan');
      });
    });
  }

  function openMenuModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0;font-size:1.08rem">Menu NeracaKu</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <div class="menu-grid">
        <button class="menu-tile" data-menu-nav="accounts" type="button">${SVG.wallet}<span>Rekening &amp; Saldo</span></button>
        <button class="menu-tile" data-menu-nav="savings" type="button">${SVG.target}<span>Tabungan &amp; Pos</span></button>
        <button class="menu-tile" data-menu-nav="portfolio" type="button">${SVG.pie}<span>Portofolio</span></button>
        <button class="menu-tile" data-menu-nav="allocation" type="button">${SVG.budget}<span>Alokasi Bulanan</span></button>
        <button class="menu-tile" data-menu-nav="recurring" type="button">${SVG.repeat}<span>Rutin &amp; Tahunan</span></button>
        <button class="menu-tile" data-menu-nav="cashflow" type="button">${SVG.trend}<span>Arus Kas</span></button>
        <button class="menu-tile" data-menu-nav="balance" type="button">${SVG.scale}<span>Neraca</span></button>
        <button class="menu-tile" data-menu-nav="ratios" type="button">${SVG.ratio}<span>Rasio Sehat</span></button>
        <button class="menu-tile" data-menu-nav="settings" type="button">${SVG.settings}<span>Setelan &amp; Tema</span></button>
      </div>
    `, (sheet) => {
      sheet.querySelectorAll('[data-menu-nav]').forEach((b) => {
        b.addEventListener('click', () => {
          currentView = b.getAttribute('data-menu-nav');
          closeModal(); render();
        });
      });
    });
  }

  function openMonthPicker() {
    let year = Number(selectedMonth.split('-')[0]);
    const renderPicker = (sheet) => {
      const curM = Number(selectedMonth.split('-')[1]);
      const curY = Number(selectedMonth.split('-')[0]);
      sheet.innerHTML = `
        <div class="row-between">
          <button class="icon-btn" id="yrPrev" type="button">${SVG.chevronLeft}</button>
          <strong style="font-size:1.1rem" class="tabular">${year}</strong>
          <button class="icon-btn" id="yrNext" type="button">${SVG.chevronRight}</button>
        </div>
        <div class="month-grid">
          ${S.MONTHS_ID.map((m, idx) => `<button class="month-cell ${year === curY && idx + 1 === curM ? 'active' : ''}" data-pick-m="${idx + 1}" type="button">${m}</button>`).join('')}
        </div>
        <button class="btn btn-surface btn-block" id="pickToday" type="button">Kembali ke Bulan Ini</button>
      `;
      sheet.querySelector('#yrPrev').addEventListener('click', () => { year--; renderPicker(sheet); });
      sheet.querySelector('#yrNext').addEventListener('click', () => { year++; renderPicker(sheet); });
      sheet.querySelector('#pickToday').addEventListener('click', () => {
        selectedMonth = S.currentMonthKey();
        selectedChartMonth = selectedMonth;
        closeModal(); render();
      });
      sheet.querySelectorAll('[data-pick-m]').forEach((btn) => {
        btn.addEventListener('click', () => {
          selectedMonth = `${year}-${String(btn.getAttribute('data-pick-m')).padStart(2, '0')}`;
          selectedChartMonth = selectedMonth;
          S.autoGenerateRecurringForMonth(selectedMonth);
          closeModal(); render();
        });
      });
    };
    openModal('', renderPicker);
  }

  // Export / Import JSON & CSV
  function downloadFile(name, content, type) {
    const blob = new Blob([content], { type });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = name;
    document.body.appendChild(a); a.click(); a.remove();
    URL.revokeObjectURL(url);
  }

  function exportJson() {
    downloadFile(`neracaku-backup-${S.jakartaTodayIso()}.json`, JSON.stringify(S.get(), null, 2), 'application/json');
    showToast('Backup JSON diunduh');
  }

  function exportCsv() {
    const st = S.get();
    const accMap = Object.fromEntries(st.accounts.map((a) => [a.id, a.name]));
    const rows = [['Tanggal', 'Jenis', 'Kategori', 'Catatan', 'Nominal', 'Akun', 'Akun Tujuan']];
    st.transactions.forEach((t) => {
      rows.push([t.date, t.type, t.category || '', String(t.note || '').replace(/"/g, '""'), t.amount, accMap[t.accountId] || '', accMap[t.toAccountId] || '']);
    });
    downloadFile(`neracaku-transaksi-${S.jakartaTodayIso()}.csv`, rows.map((r) => r.map((c) => `"${c}"`).join(',')).join('\n'), 'text/csv;charset=utf-8');
    showToast('Ekspor CSV diunduh');
  }

  function formatPeriodLabel(fromYm, toYm) {
    if (!fromYm) return '—';
    if (!toYm || fromYm === toYm) return S.formatMonthFull(fromYm);
    return `${S.formatMonthShort(fromYm)} ${fromYm.slice(0, 4)} – ${S.formatMonthShort(toYm)} ${toYm.slice(0, 4)}`;
  }

  function applyImportedState(nextState, info) {
    S.save(nextState);
    const latestYm = S.getLatestTxMonth();
    if (latestYm) {
      selectedMonth = latestYm;
      selectedChartMonth = latestYm;
    }
    closeModal();
    currentView = 'analytics';
    render();
    if (cloudStatus.signedIn && window.NeracaKuCloud) {
      showToast(`Impor berhasil (${nextState.transactions.length} tx). Menyinkronkan ke cloud...`);
      window.NeracaKuCloud.pushFullLocalState(nextState).then((res) => {
        if (res && res.ok) showToast(`Sinkronisasi selesai (${res.synced || 0} data terkirim)`);
        else if (!navigator.onLine) showToast('Tersimpan lokal — akan disinkronkan saat online');
        else showToast(`Sebagian data tertunda (${res?.pending || 0}), akan dicoba ulang`);
      });
    } else {
      const extra = info && info.format === 'EXTERNAL_V2' ? ' • Login Google di Setelan untuk sync ke HP' : '';
      showToast(`Berhasil diimpor: ${nextState.transactions.length} transaksi${extra}`);
    }
  }

  function openImportPreviewModal(parsed, info, fileName) {
    const cur = S.get();
    const isV2 = info.format === 'EXTERNAL_V2';
    const badgeLabel = isV2 ? 'Format JSON v2 (Eksternal)' : 'Backup NeracaKu';
    const defaultMergeHint = cur.isDemo
      ? 'Saat ini aplikasi masih memuat <strong>Data Demo</strong> — disarankan pilih <strong>Ganti Semua Data</strong> agar data demo tidak tercampur.'
      : 'Pilih <strong>Gabungkan / Sinkronkan</strong> untuk mempertahankan data yang sudah ada, atau <strong>Ganti Semua Data</strong> untuk mengganti seluruh isi.';

    openModal(`
      <div class="row-between">
        <div>
          <h2 class="section-title" style="margin:0;font-size:1.08rem">Pratinjau Impor &amp; Sinkronisasi</h2>
          <div class="muted small" style="margin-top:2px">${S.esc(fileName || 'backup.json')}</div>
        </div>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button" aria-label="Tutup">✕</button>
      </div>
      <div class="row-gap" style="margin-top:2px">
        <span class="status-pill status-sehat">${S.esc(badgeLabel)}</span>
        <span class="status-pill status-netral">Periode: ${S.esc(formatPeriodLabel(info.periodFrom, info.periodTo))}</span>
      </div>
      <div class="grid-2" style="gap:8px">
        <div class="card" style="padding:12px">
          <div class="small muted">Transaksi</div>
          <strong class="tabular" style="font-size:1.15rem">${info.txCount.toLocaleString('id-ID')}</strong>
        </div>
        <div class="card" style="padding:12px">
          <div class="small muted">Akun Aktif</div>
          <strong class="tabular" style="font-size:1.15rem">${info.accountCount}</strong>
        </div>
        <div class="card" style="padding:12px">
          <div class="small muted">Target / Pos Tabungan</div>
          <strong class="tabular" style="font-size:1.15rem">${info.goalCount}</strong>
        </div>
        <div class="card" style="padding:12px">
          <div class="small muted">Utang / Tagihan Tahunan</div>
          <strong class="tabular" style="font-size:1.15rem">${info.debtCount} / ${info.annualCount}</strong>
        </div>
      </div>
      <p class="muted small" style="margin:0">${defaultMergeHint}</p>
      ${isV2 ? '<p class="muted small" style="margin:0">• Target yang sudah dibeli otomatis dipindahkan ke <strong>Aset Tetap</strong> di Neraca (tanpa double counting).<br/>• Tagihan STNK dipisah ke kategori <strong>Pajak Tahunan (STNK)</strong>.<br/>• Data terhapus di file lama otomatis diabaikan.</p>' : ''}
      <div class="form-grid" style="margin-top:4px">
        <button class="btn ${cur.isDemo ? 'btn-surface' : 'btn-lime'} btn-block" id="btnConfirmImportMerge" type="button">Gabungkan / Sinkronkan</button>
        <button class="btn ${cur.isDemo ? 'btn-lime' : 'btn-danger'} btn-block" id="btnConfirmImportReplace" type="button">Ganti Semua Data</button>
      </div>
    `, (sheet) => {
      sheet.querySelector('#btnConfirmImportMerge').addEventListener('click', () => {
        try {
          const curState = S.get();
          if (isV2) {
            applyImportedState(S.importExternalV2Backup(parsed, curState, 'merge'), info);
          } else {
            const incoming = S.migrate(parsed);
            const mergeById = (a, b) => {
              const m = new Map();
              (a || []).forEach((x) => x && x.id && m.set(x.id, x));
              (b || []).forEach((x) => x && x.id && m.set(x.id, x));
              return Array.from(m.values());
            };
            const base = curState.isDemo ? incoming : S.migrate({
              ...curState,
              isDemo: false,
              accounts: mergeById(curState.accounts, incoming.accounts),
              categories: mergeById(curState.categories, incoming.categories),
              debts: mergeById(curState.debts, incoming.debts),
              goals: mergeById(curState.goals, incoming.goals),
              investments: mergeById(curState.investments, incoming.investments),
              fixedAssets: mergeById(curState.fixedAssets, incoming.fixedAssets),
              recurringRules: mergeById(curState.recurringRules, incoming.recurringRules),
              annualBills: mergeById(curState.annualBills, incoming.annualBills),
              transactions: mergeById(curState.transactions, incoming.transactions)
            });
            applyImportedState(base, info);
          }
        } catch (err) {
          showToast(err && err.message ? err.message : 'Gagal menggabungkan data');
        }
      });

      sheet.querySelector('#btnConfirmImportReplace').addEventListener('click', () => {
        try {
          const curState = S.get();
          const next = isV2 ? S.importExternalV2Backup(parsed, curState, 'replace') : S.migrate(parsed);
          applyImportedState(next, info);
        } catch (err) {
          showToast(err && err.message ? err.message : 'Gagal memulihkan data');
        }
      });
    });
  }

  function handleImportJson(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result));
        const info = S.inspectBackupJson(parsed);
        if (!info) throw new Error('Format JSON tidak dikenali');
        openImportPreviewModal(parsed, info, file.name);
      } catch (_) {
        showToast('File JSON tidak valid atau format belum didukung');
      } finally {
        e.target.value = '';
      }
    };
    reader.readAsText(file);
  }

  // PWA Install Prompt
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    document.getElementById('installBanner')?.classList.remove('hidden');
    document.getElementById('sidebarInstallBtn')?.classList.remove('hidden');
  });
  window.addEventListener('appinstalled', () => {
    deferredInstallPrompt = null;
    document.getElementById('installBanner')?.classList.add('hidden');
    document.getElementById('sidebarInstallBtn')?.classList.add('hidden');
    showToast('NeracaKu terpasang!');
  });
  async function triggerInstallPrompt() {
    if (deferredInstallPrompt) {
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      document.getElementById('installBanner')?.classList.add('hidden');
    } else {
      showToast('Gunakan menu browser: Tambah ke Layar Utama / Instal Aplikasi');
    }
  }

  // Global Event Delegation
  document.addEventListener('click', (e) => {
    const t = e.target;
    if (t.id === 'modalBackdrop') return closeModal();

    const navEl = t.closest('[data-nav]');
    if (navEl) {
      currentView = navEl.getAttribute('data-nav');
      render();
      try { window.scrollTo({ top: 0, behavior: 'smooth' }); } catch (_) {}
      return;
    }

    const actionEl = t.closest('[data-action]');
    if (actionEl) {
      const act = actionEl.getAttribute('data-action');
      if (act === 'open-add') return openQuickAddModal();
      if (act === 'open-menu') return openMenuModal();
      if (act === 'open-month-picker') return openMonthPicker();
      if (act === 'open-add-account') return openAccountModal(null);
      if (act === 'open-add-goal') return openAddGoalModal();
      if (act === 'open-add-investment') return openInvestmentModal(null);
      if (act === 'open-add-recurring') return openAddRecurringModal();
      if (act === 'open-add-annual') return openAddAnnualModal();
      if (act === 'open-add-debt') return openAddDebtModal();
      if (act === 'close-modal') return closeModal();
      if (act === 'export-json') return exportJson();
      if (act === 'export-csv') return exportCsv();
      if (act === 'save-usd-rate') {
        const val = S.parseAmountId(document.getElementById('usdRateInput')?.value);
        if (val > 0) {
          S.save({ ...S.get(), usdToIdrRate: val });
          render();
          showToast(`Kurs USD disimpan: ${S.formatRpRaw(val)}`);
        }
        return;
      }
      if (act === 'load-demo') {
        S.resetToDemo();
        selectedMonth = S.currentMonthKey();
        selectedChartMonth = selectedMonth;
        render();
        return showToast('Data demo dimuat ulang');
      }
      if (act === 'clear-all') {
        if (confirm('Hapus semua transaksi, target, investasi, dan utang dari perangkat ini?')) {
          S.resetToEmpty();
          render();
          showToast('Semua data dihapus');
        }
        return;
      }
    }

    const shiftEl = t.closest('[data-month-shift]');
    if (shiftEl) {
      selectedMonth = S.shiftMonth(selectedMonth, Number(shiftEl.getAttribute('data-month-shift')));
      selectedChartMonth = selectedMonth;
      S.autoGenerateRecurringForMonth(selectedMonth);
      return render();
    }

    const jumpEl = t.closest('[data-jump-month]');
    if (jumpEl) {
      selectedMonth = jumpEl.getAttribute('data-jump-month');
      selectedChartMonth = selectedMonth;
      return render();
    }

    const chartEl = t.closest('[data-chart-month]');
    if (chartEl) {
      selectedChartMonth = chartEl.getAttribute('data-chart-month');
      return render();
    }

    const donutEl = t.closest('[data-donut-class]');
    if (donutEl) {
      const k = donutEl.getAttribute('data-donut-class');
      selectedDonutClass = selectedDonutClass === k ? null : k;
      return render();
    }

    const filtEl = t.closest('[data-tx-filter]');
    if (filtEl) { txFilterType = filtEl.getAttribute('data-tx-filter'); return render(); }

    const ledgerEl = t.closest('[data-open-ledger]');
    if (ledgerEl) return openAccountLedgerModal(ledgerEl.getAttribute('data-open-ledger'));

    const editAccEl = t.closest('[data-edit-account]');
    if (editAccEl) return openAccountModal(editAccEl.getAttribute('data-edit-account'));

    const topupAccEl = t.closest('[data-quick-topup]');
    if (topupAccEl) {
      const accId = topupAccEl.getAttribute('data-quick-topup');
      const bal = S.computeAccountBalance(S.getAccount(accId));
      return openQuickAddModal({
        type: 'TRANSFER',
        accountId: 'acc_bca',
        toAccountId: accId,
        amount: Math.abs(bal),
        note: 'Top-Up Tutup Saldo Negatif'
      });
    }

    const fixPlEl = t.closest('[data-fix-paylater]');
    if (fixPlEl) {
      const accId = fixPlEl.getAttribute('data-fix-paylater');
      const cur = S.get();
      const target = cur.transactions.find((x) => x.type === 'EXPENSE' && x.accountId === accId);
      const card = cur.accounts.find((a) => a.group === 'LIABILITY_CARD' && a.active);
      if (!target || !card) return showToast('Tidak ada pengeluaran untuk dialihkan ke PayLater');
      S.save({
        ...cur,
        transactions: cur.transactions.map((x) => x.id === target.id ? { ...x, accountId: card.id } : x)
      });
      render();
      return showToast(`Pengeluaran "${target.note}" dialihkan ke ${card.name}`);
    }

    const delTxEl = t.closest('[data-del-tx]');
    if (delTxEl) {
      const id = delTxEl.getAttribute('data-del-tx');
      const cur = S.get();
      const target = cur.transactions.find((x) => x.id === id);
      const dismissedPeriods = (target && target.recurringKey)
        ? [...new Set([...(cur.dismissedPeriods || []), target.recurringKey])]
        : cur.dismissedPeriods;
      S.save({ ...cur, dismissedPeriods, transactions: cur.transactions.filter((x) => x.id !== id) });
      queueCloud({ collection: 'transactions', id, action: 'delete' });
      render();
      return showToast(target?.recurringKey ? 'Transaksi rutin dihapus (tidak akan muncul lagi bulan ini)' : 'Transaksi dihapus');
    }

    const topupGoalEl = t.closest('[data-topup-goal]');
    if (topupGoalEl) {
      return openQuickAddModal({ type: 'GOAL_DEPOSIT', goalId: topupGoalEl.getAttribute('data-topup-goal'), note: 'Setor Target Tabungan' });
    }

    const realizeEl = t.closest('[data-realize-goal]');
    if (realizeEl) return openRealizeGoalModal(realizeEl.getAttribute('data-realize-goal'));

    const delGoalEl = t.closest('[data-del-goal]');
    if (delGoalEl) {
      const id = delGoalEl.getAttribute('data-del-goal');
      const cur = S.get();
      S.save({ ...cur, goals: cur.goals.filter((g) => g.id !== id) });
      queueCloud({ collection: 'goals', id, action: 'delete' });
      render();
      return showToast('Pos dihapus');
    }

    const editInvEl = t.closest('[data-edit-inv]');
    if (editInvEl) return openInvestmentModal(editInvEl.getAttribute('data-edit-inv'));

    const delInvEl = t.closest('[data-del-inv]');
    if (delInvEl) {
      const id = delInvEl.getAttribute('data-del-inv');
      const cur = S.get();
      S.save({ ...cur, investments: cur.investments.filter((i) => i.id !== id) });
      render();
      return showToast('Instrumen dihapus');
    }

    const delRecEl = t.closest('[data-del-recurring]');
    if (delRecEl) {
      const id = delRecEl.getAttribute('data-del-recurring');
      const cur = S.get();
      S.save({ ...cur, recurringRules: cur.recurringRules.filter((r) => r.id !== id) });
      render();
      return showToast('Aturan rutin dihapus');
    }

    const payAnnEl = t.closest('[data-pay-annual]');
    if (payAnnEl) {
      const id = payAnnEl.getAttribute('data-pay-annual');
      const cur = S.get();
      const bill = cur.annualBills.find((b) => b.id === id);
      if (!bill) return;
      const [y, m, d] = bill.dueDate.split('-').map(Number);
      const nextDue = `${y + 1}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
      const newTx = {
        id: S.uid('tx'),
        date: S.jakartaTodayIso(),
        type: 'EXPENSE',
        amount: bill.annualAmount,
        categoryId: bill.categoryId || 'cat_exp_stnk',
        category: S.getCategory(bill.categoryId)?.name || 'Tagihan Tahunan',
        note: `Pembayaran: ${bill.name}`,
        accountId: bill.accountId || 'acc_bca',
        toAccountId: null
      };
      S.save({
        ...cur,
        isDemo: false,
        annualBills: cur.annualBills.map((b) => b.id === id ? { ...b, dueDate: nextDue } : b),
        transactions: [newTx, ...cur.transactions].sort((a, b) => b.date.localeCompare(a.date))
      });
      queueCloud({ collection: 'transactions', id: newTx.id, action: 'upsert', data: newTx });
      render();
      return showToast(`${bill.name} dibayar & jadwal dimajukan ke ${S.formatDateShortId(nextDue)}`);
    }

    const delAnnEl = t.closest('[data-del-annual]');
    if (delAnnEl) {
      const id = delAnnEl.getAttribute('data-del-annual');
      const cur = S.get();
      S.save({ ...cur, annualBills: cur.annualBills.filter((b) => b.id !== id) });
      render();
      return showToast('Tagihan tahunan dihapus');
    }

    const delDebtEl = t.closest('[data-del-debt]');
    if (delDebtEl) {
      const id = delDebtEl.getAttribute('data-del-debt');
      const cur = S.get();
      S.save({ ...cur, debts: cur.debts.filter((d) => d.id !== id) });
      queueCloud({ collection: 'debts', id, action: 'delete' });
      render();
      return showToast('Utang dihapus');
    }

    const presetEl = t.closest('[data-budget-preset]');
    if (presetEl) {
      const p = presetEl.getAttribute('data-budget-preset');
      const cur = S.get();
      const allocs = p === '50_30_20'
        ? { TETAP: 50, VARIABEL: 18, DISKRESIONER: 12, TABUNGAN: 15, CADANGAN: 5 }
        : p === '40_30_20_10'
          ? { TETAP: 40, VARIABEL: 20, DISKRESIONER: 10, TABUNGAN: 20, CADANGAN: 10 }
          : cur.budgetConfig.allocations;
      S.save({ ...cur, budgetConfig: { ...cur.budgetConfig, preset: p, unit: p === 'CUSTOM' ? cur.budgetConfig.unit : 'PCT', allocations: allocs } });
      return render();
    }

    const unitEl = t.closest('[data-budget-unit]');
    if (unitEl) {
      const cur = S.get();
      S.save({ ...cur, budgetConfig: { ...cur.budgetConfig, unit: unitEl.getAttribute('data-budget-unit') } });
      return render();
    }

    const modeEl = t.closest('[data-theme-mode]');
    if (modeEl) { S.saveTheme({ mode: modeEl.getAttribute('data-theme-mode') }); return render(); }

    const accThemeEl = t.closest('[data-theme-accent]');
    if (accThemeEl) { S.saveTheme({ accentHex: accThemeEl.getAttribute('data-theme-accent') }); return render(); }

    const denEl = t.closest('[data-theme-density]');
    if (denEl) { S.saveTheme({ density: denEl.getAttribute('data-theme-density') }); return render(); }

    const radEl = t.closest('[data-theme-radius]');
    if (radEl) { S.saveTheme({ radius: radEl.getAttribute('data-theme-radius') }); return render(); }
  });

  // Topbar controls
  document.getElementById('btnBack')?.addEventListener('click', () => { currentView = 'analytics'; render(); });
  document.getElementById('btnPrivacy')?.addEventListener('click', () => {
    S.saveTheme({ privacy: !S.isPrivate() });
    render();
    showToast(S.isPrivate() ? 'Mode Privasi aktif (nominal disembunyikan)' : 'Nominal ditampilkan');
  });
  document.getElementById('installBannerBtn')?.addEventListener('click', triggerInstallPrompt);
  document.getElementById('sidebarInstallBtn')?.addEventListener('click', triggerInstallPrompt);

  window.addEventListener('online', updateSyncLabel);
  window.addEventListener('offline', updateSyncLabel);

  // Firebase Firestore Offline-First Merge
  if (window.NeracaKuCloud && typeof window.NeracaKuCloud.init === 'function') {
    window.NeracaKuCloud.init({
      onStateChange(nextStatus) {
        cloudStatus = { ...cloudStatus, ...nextStatus };
        updateSyncLabel();
        if (currentView === 'settings') render();
      },
      onRemoteMerge(colName, items) {
        const cur = S.get();
        if (!['accounts', 'transactions', 'goals', 'debts'].includes(colName)) return;
        const pendingOps = (window.NeracaKuCloud.getPendingOps ? window.NeracaKuCloud.getPendingOps() : []).filter((op) => op.collection === colName);
        if (items.length === 0 && (cur[colName] || []).length > 0 && (cur.isDemo || pendingOps.length > 0)) return;
        const localById = new Map();
        (cur[colName] || []).forEach((item) => { if (item && item.id) localById.set(item.id, item); });
        const byId = new Map();
        items.forEach((raw) => {
          const prev = localById.get(raw.id);
          if (prev) {
            // Preserve richer v4 local metadata that Firestore schema doesn't store
            byId.set(raw.id, {
              ...raw,
              ...(prev.type && ['GOAL_DEPOSIT', 'GOAL_WITHDRAW', 'INVEST_TRADE', 'DEBT_PAYMENT', 'RECEIVABLE'].includes(prev.type) ? { type: prev.type, txType: prev.type } : {}),
              ...(prev.categoryId ? { categoryId: prev.categoryId } : {}),
              ...(prev.goalId ? { goalId: prev.goalId } : {}),
              ...(prev.isCapitalizeOutflow ? { isCapitalizeOutflow: true } : {}),
              ...(prev.principalAmount !== undefined ? { principalAmount: prev.principalAmount } : {}),
              ...(prev.feeAmount !== undefined ? { feeAmount: prev.feeAmount } : {}),
              ...(prev.debtId ? { debtId: prev.debtId } : {}),
              ...(prev.tradeDirection ? { tradeDirection: prev.tradeDirection } : {}),
              ...(prev.receivableDirection ? { receivableDirection: prev.receivableDirection } : {}),
              ...(prev.recurringKey ? { recurringKey: prev.recurringKey } : {}),
              ...(prev.group ? { group: prev.group } : {}),
              ...(prev.active !== undefined ? { active: prev.active } : {}),
              ...(prev.kind ? { kind: prev.kind } : {}),
              ...(prev.storageAccountId ? { storageAccountId: prev.storageAccountId } : {}),
              ...(prev.status ? { status: prev.status } : {}),
              ...(prev.realizeMode ? { realizeMode: prev.realizeMode } : {}),
              ...(prev.interestRate !== undefined ? { interestRate: prev.interestRate } : {})
            });
          } else {
            byId.set(raw.id, raw);
          }
        });
        pendingOps.forEach((op) => {
          if (op.action === 'delete') byId.delete(op.id);
          else if (op.data) byId.set(op.id, { id: op.id, ...op.data });
        });
        const merged = S.migrate({ ...cur, isDemo: items.length > 0 ? false : cur.isDemo, [colName]: Array.from(byId.values()) });
        S.save(merged);
        render();
      }
    });
  }

  // Register Service Worker
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }

  updateSyncLabel();
  render();
})();
