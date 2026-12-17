/**
 * Main controller for LNCT Lost & Found Portal UI:
 * Handles navigation, auth flows, photo upload, item reporting, search/filters, claims, and admin dashboard.
 */
(() => {
  const $ = (id) => document.getElementById(id);

  function showToast(message, type = 'info') {
    const container = $('toastContainer');
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 4000);
  }

  function setAlert(el, message, kind = 'error') {
    if (!el) return;
    if (!message) {
      el.classList.add('hidden');
      el.textContent = '';
      return;
    }
    el.className = `form-alert ${kind}`;
    el.textContent = message;
    el.classList.remove('hidden');
  }

  function clearErrors(ids) {
    ids.forEach((id) => {
      const el = $(id);
      if (el) el.textContent = '';
    });
  }

  // ---------- View Routing ----------
  function switchView(viewName) {
    AppState.currentView = viewName;
    document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));
    const target = $(`view-${viewName}`);
    if (target) target.classList.add('active');

    document.querySelectorAll('.nav-link').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.view === viewName);
    });
    $('navLinks').classList.remove('open');

    if (viewName === 'home') loadHomeData();
    if (viewName === 'listings') loadListings();
    if (viewName === 'report') syncReportAuthBanner();
    if (viewName === 'my-claims') loadMyClaims();
    if (viewName === 'admin') loadAdminDashboard();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  // ---------- Auth State & Header Rendering ----------
  function renderAuthHeader() {
    const user = AppState.currentUser;
    const navAuth = $('navAuth');
    const navMyClaims = $('navMyClaims');
    const navAdmin = $('navAdmin');

    if (!user) {
      navMyClaims.classList.add('hidden');
      navAdmin.classList.add('hidden');
      navAuth.innerHTML = `<button class="btn btn-outline btn-sm" id="btnOpenAuth">Log In / Register</button>`;
      $('btnOpenAuth').addEventListener('click', () => switchView('auth'));
      return;
    }

    navMyClaims.classList.remove('hidden');
    const isStaffOrAdmin = user.role === 'ADMIN' || user.role === 'STAFF';
    navAdmin.classList.toggle('hidden', !isStaffOrAdmin);

    navAuth.innerHTML = `
      <span class="user-pill">
        <span>${Components.escapeHtml(user.fullName)}</span>
        <span class="user-role-tag">${Components.escapeHtml(user.role)}</span>
      </span>
      <button class="btn btn-outline btn-sm" id="btnLogout">Logout</button>
    `;

    $('btnLogout').addEventListener('click', async () => {
      try {
        await ApiClient.auth.logout();
      } catch (_) {}
      ApiClient.setToken('');
      AppState.currentUser = null;
      renderAuthHeader();
      syncReportAuthBanner();
      showToast('Logged out successfully.');
      if (AppState.currentView === 'admin' || AppState.currentView === 'my-claims') {
        switchView('home');
      }
    });
  }

  function syncReportAuthBanner() {
    const banner = $('reportAuthBanner');
    if (banner) banner.classList.toggle('hidden', Boolean(AppState.currentUser));
  }

  async function bootstrapSession() {
    try {
      const res = await ApiClient.auth.me();
      AppState.currentUser = res.user || null;
    } catch (_) {
      AppState.currentUser = null;
    }
    renderAuthHeader();
    syncReportAuthBanner();
  }

  // ---------- Home View ----------
  async function loadHomeData() {
    try {
      const res = await ApiClient.items.list({ sort: 'newest' });
      AppState.items = res.items || [];
      AppState.metrics = res.metrics || AppState.metrics;

      $('statTotal').textContent = AppState.metrics.totalItems ?? 0;
      $('statLost').textContent = AppState.metrics.lostReports ?? 0;
      $('statFound').textContent = AppState.metrics.foundReports ?? 0;
      $('statRecovered').textContent = AppState.metrics.recoveredItems ?? 0;

      const featured = AppState.items.slice(0, 4);
      const grid = $('homeFeaturedGrid');
      grid.innerHTML = featured.length
        ? featured.map(Components.renderItemCard).join('')
        : `<div class="empty-state">No campus items reported yet. Be the first to post!</div>`;
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  // ---------- Listings Search & Filter ----------
  let searchTimer = null;
  async function loadListings() {
    const params = {
      q: $('searchKeyword').value,
      type: $('filterType').value,
      category: $('filterCategory').value,
      status: $('filterStatus').value,
      sort: $('filterSort').value
    };
    try {
      const res = await ApiClient.items.list(params);
      const items = res.items || [];
      AppState.items = items;
      $('listingsCount').textContent = `Showing ${items.length} campus listing${items.length === 1 ? '' : 's'}`;
      $('listingsGrid').innerHTML = items.length
        ? items.map(Components.renderItemCard).join('')
        : `<div class="empty-state">No items match your current search or filter criteria.</div>`;
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  // ---------- Auth Forms ----------
  function bindAuthEvents() {
    document.querySelectorAll('.auth-tab').forEach((tab) => {
      tab.addEventListener('click', () => {
        const mode = tab.dataset.authTab;
        document.querySelectorAll('.auth-tab').forEach((t) => t.classList.toggle('active', t === tab));
        $('loginForm').classList.toggle('hidden', mode !== 'login');
        $('registerForm').classList.toggle('hidden', mode !== 'register');
      });
    });

    document.querySelectorAll('.demo-chip').forEach((chip) => {
      chip.addEventListener('click', () => {
        $('loginEmail').value = chip.dataset.email;
        $('loginPassword').value = chip.dataset.pass;
        $('loginForm').requestSubmit();
      });
    });

    $('loginForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      clearErrors(['errLoginEmail', 'errLoginPassword']);
      setAlert($('loginAlert'), '');

      const collegeEmail = $('loginEmail').value;
      const password = $('loginPassword').value;
      const errors = Validator.validateLogin({ collegeEmail, password });
      if (errors.collegeEmail) $('errLoginEmail').textContent = errors.collegeEmail;
      if (errors.password) $('errLoginPassword').textContent = errors.password;
      if (Object.keys(errors).length) return;

      try {
        const res = await ApiClient.auth.login({ collegeEmail, password });
        ApiClient.setToken(res.token);
        AppState.currentUser = res.user;
        renderAuthHeader();
        syncReportAuthBanner();
        showToast(`Welcome back, ${res.user.fullName}!`, 'success');
        switchView(res.user.role === 'ADMIN' || res.user.role === 'STAFF' ? 'admin' : 'listings');
      } catch (err) {
        setAlert($('loginAlert'), err.message, 'error');
      }
    });

    $('registerForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      clearErrors(['errRegName', 'errRegEmail', 'errRegPassword']);
      setAlert($('registerAlert'), '');

      const payload = {
        fullName: $('regName').value,
        role: $('regRole').value,
        collegeEmail: $('regEmail').value,
        department: $('regDept').value,
        campusIdNo: $('regCampusId').value,
        phone: $('regPhone').value,
        password: $('regPassword').value
      };
      const errors = Validator.validateRegister(payload);
      if (errors.fullName) $('errRegName').textContent = errors.fullName;
      if (errors.collegeEmail) $('errRegEmail').textContent = errors.collegeEmail;
      if (errors.password) $('errRegPassword').textContent = errors.password;
      if (Object.keys(errors).length) return;

      try {
        const res = await ApiClient.auth.register(payload);
        ApiClient.setToken(res.token);
        AppState.currentUser = res.user;
        renderAuthHeader();
        syncReportAuthBanner();
        showToast('Account created successfully!', 'success');
        switchView('listings');
      } catch (err) {
        setAlert($('registerAlert'), err.message, 'error');
      }
    });
  }

  // ---------- Report Item & Photo Upload ----------
  function setReportType(type) {
    $('reportTypeInput').value = type;
    document.querySelectorAll('#reportTypeToggle .seg-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.type === type);
    });
  }

  function clearPendingPhoto() {
    AppState.pendingPhoto = null;
    $('itemPhoto').value = '';
    $('uploadPreviewWrap').classList.add('hidden');
    $('uploadPlaceholder').classList.remove('hidden');
    $('errItemPhoto').textContent = '';
  }

  function bindReportEvents() {
    $('itemDate').valueAsDate = new Date();

    document.querySelectorAll('#reportTypeToggle .seg-btn').forEach((btn) => {
      btn.addEventListener('click', () => setReportType(btn.dataset.type));
    });

    $('btnReportLoginPrompt').addEventListener('click', () => switchView('auth'));

    $('itemPhoto').addEventListener('change', (e) => {
      const file = e.target.files[0];
      $('errItemPhoto').textContent = '';
      if (!file) return;

      const err = Validator.validateImageFile(file);
      if (err) {
        $('errItemPhoto').textContent = err;
        clearPendingPhoto();
        return;
      }

      const reader = new FileReader();
      reader.onload = () => {
        AppState.pendingPhoto = {
          fileName: file.name,
          mimeType: file.type,
          imageData: reader.result
        };
        $('uploadPreviewImg').src = reader.result;
        $('uploadFileName').textContent = `${file.name} (${Math.round(file.size / 1024)} KB)`;
        $('uploadPlaceholder').classList.add('hidden');
        $('uploadPreviewWrap').classList.remove('hidden');
      };
      reader.readAsDataURL(file);
    });

    $('btnRemovePhoto').addEventListener('click', (e) => {
      e.preventDefault();
      e.stopPropagation();
      clearPendingPhoto();
    });

    $('btnResetReport').addEventListener('click', () => {
      clearPendingPhoto();
      setAlert($('reportAlert'), '');
      $('reportMatchesBanner').classList.add('hidden');
      setTimeout(() => { $('itemDate').valueAsDate = new Date(); }, 0);
    });

    $('reportForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      clearErrors(['errItemTitle', 'errItemCategory', 'errItemLocation', 'errItemDate', 'errItemDescription']);
      setAlert($('reportAlert'), '');
      $('reportMatchesBanner').classList.add('hidden');

      if (!AppState.currentUser) {
        setAlert($('reportAlert'), 'Please log in with your college email before submitting a report.', 'error');
        return;
      }

      const payload = {
        reportType: $('reportTypeInput').value,
        title: $('itemTitle').value,
        category: $('itemCategory').value,
        location: $('itemLocation').value,
        eventDate: $('itemDate').value,
        description: $('itemDescription').value,
        distinguishingMarks: $('itemMarks').value,
        qrTagCode: $('itemQrTag').value
      };

      const errors = Validator.validateReportItem(payload);
      if (errors.title) $('errItemTitle').textContent = errors.title;
      if (errors.category) $('errItemCategory').textContent = errors.category;
      if (errors.location) $('errItemLocation').textContent = errors.location;
      if (errors.eventDate) $('errItemDate').textContent = errors.eventDate;
      if (errors.description) $('errItemDescription').textContent = errors.description;
      if (Object.keys(errors).length) return;

      const submitBtn = $('btnSubmitReport');
      submitBtn.disabled = true;
      submitBtn.textContent = 'Submitting...';

      try {
        if (AppState.pendingPhoto) {
          const uploadRes = await ApiClient.uploads.uploadBase64(AppState.pendingPhoto);
          payload.imageId = uploadRes.image.id;
        }
        const created = await ApiClient.items.create(payload);
        showToast('Item report published to campus portal!', 'success');
        setAlert($('reportAlert'), 'Report saved! Your listing is now live in Search Listings.', 'success');

        const matches = created.potentialMatches || [];
        if (matches.length) {
          const banner = $('reportMatchesBanner');
          banner.innerHTML = `
            <h4 style="margin:0 0 6px;">Possible Campus Matches Found (${matches.length})</h4>
            <p style="margin:0;font-size:0.88rem;color:var(--text-muted);">
              Our matching engine spotted existing listings that might correspond to your item:
            </p>
            <div class="match-list">
              ${matches.map((m) => `
                <div class="match-item">
                  <div>
                    <strong>${Components.escapeHtml(m.title)}</strong> ${Components.typeBadge(m.reportType)}
                    <div style="font-size:0.8rem;color:var(--text-muted)">${Components.escapeHtml(m.location)} · ${Components.escapeHtml(m.matchReason)}</div>
                  </div>
                  <button type="button" class="btn btn-primary btn-sm btn-inspect-item" data-id="${Components.escapeHtml(m.itemId)}">Inspect</button>
                </div>
              `).join('')}
            </div>
          `;
          banner.classList.remove('hidden');
        }

        $('reportForm').reset();
        $('itemDate').valueAsDate = new Date();
        clearPendingPhoto();
        setReportType(payload.reportType);
      } catch (err) {
        setAlert($('reportAlert'), err.message, 'error');
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = 'Submit Report';
      }
    });
  }

  // ---------- Item Detail Modal & Claim Flow ----------
  async function openItemModal(itemId) {
    try {
      const res = await ApiClient.items.detail(itemId);
      const item = res.item;
      const body = $('itemModalBody');
      body.innerHTML = Components.renderItemModal(item, AppState.currentUser);
      $('itemModalBackdrop').classList.remove('hidden');

      const loginBtn = $('btnModalGoLogin');
      if (loginBtn) {
        loginBtn.addEventListener('click', () => {
          closeModal();
          switchView('auth');
        });
      }

      const claimForm = $('modalClaimForm');
      if (claimForm) {
        claimForm.addEventListener('submit', async (e) => {
          e.preventDefault();
          const proofDetails = $('claimProofInput').value;
          const contactNote = $('claimContactInput').value;
          const alertEl = $('claimFormAlert');
          setAlert(alertEl, '');

          if (!proofDetails || proofDetails.trim().length < 8) {
            setAlert(alertEl, 'Please enter at least 8 characters of identifying proof.', 'error');
            return;
          }

          try {
            await ApiClient.items.submitClaim(item.id, { proofDetails, contactNote });
            showToast('Claim submitted! Item status updated to Claim pending.', 'success');
            await openItemModal(item.id);
            refreshActiveView();
          } catch (err) {
            setAlert(alertEl, err.message, 'error');
          }
        });
      }

      body.querySelectorAll('.btn-claim-action').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const claimId = btn.dataset.claimId;
          const claimStatus = btn.dataset.status;
          const noteEl = body.querySelector(`.handover-note-input[data-claim-id="${claimId}"]`);
          const handoverNotes = noteEl ? noteEl.value : '';
          try {
            await ApiClient.claims.verify(claimId, { claimStatus, handoverNotes });
            showToast(`Claim updated to ${claimStatus.replace('_', ' ')}`, 'success');
            await openItemModal(item.id);
            refreshActiveView();
          } catch (err) {
            showToast(err.message, 'error');
          }
        });
      });

      body.querySelectorAll('.btn-open-match').forEach((btn) => {
        btn.addEventListener('click', () => openItemModal(btn.dataset.id));
      });
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  function closeModal() {
    $('itemModalBackdrop').classList.add('hidden');
  }

  // ---------- My Claims View ----------
  async function loadMyClaims() {
    const container = $('myClaimsList');
    if (!AppState.currentUser) {
      container.innerHTML = `<div class="empty-state">Log in to view your submitted claims.</div>`;
      return;
    }
    try {
      const res = await ApiClient.claims.my();
      const claims = res.claims || [];
      if (!claims.length) {
        container.innerHTML = `<div class="empty-state">You have not submitted any claim requests yet.</div>`;
        return;
      }
      container.innerHTML = claims.map((c) => `
        <div class="claim-row-card">
          <div>
            <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-bottom:6px;">
              <strong>${Components.escapeHtml(c.itemTitle || c.itemId)}</strong>
              ${c.itemType ? Components.typeBadge(c.itemType) : ''}
              ${Components.claimStatusBadge(c.claimStatus)}
            </div>
            <p style="margin:0 0 6px;font-size:0.88rem;"><strong>Proof Submitted:</strong> ${Components.escapeHtml(c.proofDetails)}</p>
            ${c.handoverNotes ? `<p style="margin:0;font-size:0.85rem;color:#065f46;"><strong>Handover Notes:</strong> ${Components.escapeHtml(c.handoverNotes)}</p>` : ''}
            <small style="color:var(--text-muted);">Submitted ${Components.escapeHtml(c.createdAt)}</small>
          </div>
          <button type="button" class="btn btn-outline btn-sm btn-inspect-item" data-id="${Components.escapeHtml(c.itemId)}">View Item</button>
        </div>
      `).join('');
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  // ---------- Admin Dashboard ----------
  async function loadAdminDashboard() {
    if (!AppState.currentUser || (AppState.currentUser.role !== 'ADMIN' && AppState.currentUser.role !== 'STAFF')) {
      $('adminKpiGrid').innerHTML = `<div class="empty-state">Admin or Staff login required to access this dashboard.</div>`;
      $('adminItemsTbody').innerHTML = '';
      $('adminClaimsTbody').innerHTML = '';
      return;
    }
    try {
      const res = await ApiClient.admin.dashboard();
      AppState.adminData = res;
      renderAdminDashboard();
    } catch (err) {
      showToast(err.message, 'error');
    }
  }

  function renderAdminDashboard() {
    const m = AppState.adminData.metrics || {};
    $('adminKpiGrid').innerHTML = `
      <div class="kpi-card"><small>Total Reports</small><strong>${m.totalItems ?? 0}</strong></div>
      <div class="kpi-card"><small>Lost Reports</small><strong class="text-danger">${m.lostReports ?? 0}</strong></div>
      <div class="kpi-card"><small>Found Reports</small><strong class="text-success">${m.foundReports ?? 0}</strong></div>
      <div class="kpi-card"><small>Open Items</small><strong>${m.openItems ?? 0}</strong></div>
      <div class="kpi-card"><small>Claim Pending</small><strong style="color:var(--warning);">${m.claimPendingItems ?? 0}</strong></div>
      <div class="kpi-card"><small>Recovered Items</small><strong class="text-primary">${m.recoveredItems ?? 0}</strong></div>
    `;

    const typeFilter = $('adminFilterType').value;
    const statusFilter = $('adminFilterStatus').value;
    const filteredItems = (AppState.adminData.items || []).filter((it) => {
      if (typeFilter !== 'ALL' && it.reportType !== typeFilter) return false;
      if (statusFilter !== 'ALL' && it.status !== statusFilter) return false;
      return true;
    });

    $('adminItemsTbody').innerHTML = filteredItems.length
      ? filteredItems.map((it) => `
          <tr>
            <td>
              <strong>${Components.escapeHtml(it.title)}</strong>
              <div style="font-size:0.78rem;color:var(--text-muted);">${Components.escapeHtml(it.eventDate)}</div>
            </td>
            <td>${Components.typeBadge(it.reportType)}</td>
            <td>
              <div>${Components.escapeHtml(it.location)}</div>
              <small style="color:var(--text-muted);">${Components.escapeHtml(it.category)}</small>
            </td>
            <td>${Components.escapeHtml(it.reporterName || '')}</td>
            <td>${Components.statusBadge(it.status)}</td>
            <td>${it.claimCount || 0}</td>
            <td>
              <div class="table-actions">
                <button type="button" class="btn btn-outline btn-sm btn-inspect-item" data-id="${Components.escapeHtml(it.id)}">Inspect</button>
                <select class="status-select admin-status-select" data-id="${Components.escapeHtml(it.id)}" aria-label="Change item status">
                  <option value="OPEN" ${it.status === 'OPEN' ? 'selected' : ''}>Open</option>
                  <option value="CLAIM_PENDING" ${it.status === 'CLAIM_PENDING' ? 'selected' : ''}>Claim pending</option>
                  <option value="RECOVERED" ${it.status === 'RECOVERED' ? 'selected' : ''}>Recovered</option>
                </select>
                <button type="button" class="btn btn-danger-soft btn-sm btn-admin-delete" data-id="${Components.escapeHtml(it.id)}" data-title="${Components.escapeHtml(it.title)}">Delete</button>
              </div>
            </td>
          </tr>
        `).join('')
      : `<tr><td colspan="7" style="text-align:center;color:var(--text-muted);">No items match these filters.</td></tr>`;

    const claims = AppState.adminData.claims || [];
    $('adminClaimsTbody').innerHTML = claims.length
      ? claims.map((c) => `
          <tr>
            <td>
              <strong>${Components.escapeHtml(c.itemTitle || c.itemId)}</strong>
              <div style="font-size:0.78rem;color:var(--text-muted);">${Components.escapeHtml(c.itemLocation || '')}</div>
            </td>
            <td>
              <div>${Components.escapeHtml(c.claimantName || '')}</div>
              <small style="color:var(--text-muted);">${Components.escapeHtml(c.claimantEmail || '')}</small>
            </td>
            <td style="max-width:280px;">${Components.escapeHtml(c.proofDetails)}</td>
            <td>${Components.claimStatusBadge(c.claimStatus)}</td>
            <td>
              <div class="table-actions">
                <button type="button" class="btn btn-outline btn-sm btn-inspect-item" data-id="${Components.escapeHtml(c.itemId)}">Inspect</button>
                ${(c.claimStatus === 'PENDING' || c.claimStatus === 'VERIFIED') ? `
                  <button type="button" class="btn btn-success btn-sm btn-admin-claim-act" data-claim-id="${Components.escapeHtml(c.id)}" data-status="HANDED_OVER">Handover</button>
                  <button type="button" class="btn btn-danger-soft btn-sm btn-admin-claim-act" data-claim-id="${Components.escapeHtml(c.id)}" data-status="REJECTED">Reject</button>
                ` : ''}
              </div>
            </td>
          </tr>
        `).join('')
      : `<tr><td colspan="5" style="text-align:center;color:var(--text-muted);">No claims recorded yet.</td></tr>`;
  }

  function refreshActiveView() {
    if (AppState.currentView === 'home') loadHomeData();
    else if (AppState.currentView === 'listings') loadListings();
    else if (AppState.currentView === 'my-claims') loadMyClaims();
    else if (AppState.currentView === 'admin') loadAdminDashboard();
  }

  // ---------- Global Wiring ----------
  function bindGlobalEvents() {
    $('navToggle').addEventListener('click', () => {
      const links = $('navLinks');
      const open = links.classList.toggle('open');
      $('navToggle').setAttribute('aria-expanded', String(open));
    });

    document.querySelectorAll('[data-view]').forEach((btn) => {
      btn.addEventListener('click', () => switchView(btn.dataset.view));
    });
    document.querySelector('[data-nav="home"]').addEventListener('click', (e) => {
      e.preventDefault();
      switchView('home');
    });

    $('ctaReportLost').addEventListener('click', () => {
      setReportType('LOST');
      switchView('report');
    });
    $('ctaReportFound').addEventListener('click', () => {
      setReportType('FOUND');
      switchView('report');
    });
    $('ctaSearchListings').addEventListener('click', () => switchView('listings'));
    $('btnViewAllListings').addEventListener('click', () => switchView('listings'));
    $('btnListingsReport').addEventListener('click', () => switchView('report'));

    $('searchKeyword').addEventListener('input', () => {
      clearTimeout(searchTimer);
      searchTimer = setTimeout(loadListings, 220);
    });
    ['filterType', 'filterCategory', 'filterStatus', 'filterSort'].forEach((id) => {
      $(id).addEventListener('change', loadListings);
    });
    $('btnResetFilters').addEventListener('click', () => {
      $('searchKeyword').value = '';
      $('filterType').value = 'ALL';
      $('filterCategory').value = 'all';
      $('filterStatus').value = 'ALL';
      $('filterSort').value = 'newest';
      loadListings();
    });

    // Delegated inspect & admin table actions
    document.addEventListener('click', async (e) => {
      const inspectBtn = e.target.closest('.btn-inspect-item');
      if (inspectBtn) {
        openItemModal(inspectBtn.dataset.id);
        return;
      }
      const delBtn = e.target.closest('.btn-admin-delete');
      if (delBtn) {
        if (!confirm(`Remove "${delBtn.dataset.title}" from campus listings?`)) return;
        try {
          await ApiClient.admin.deleteItem(delBtn.dataset.id);
          showToast('Listing removed.', 'success');
          loadAdminDashboard();
        } catch (err) {
          showToast(err.message, 'error');
        }
        return;
      }
      const adminClaimBtn = e.target.closest('.btn-admin-claim-act');
      if (adminClaimBtn) {
        const status = adminClaimBtn.dataset.status;
        const handoverNotes = status === 'HANDED_OVER'
          ? (prompt('Enter verification / handover note (optional):', 'Verified student ID and handed over at desk.') || '')
          : '';
        try {
          await ApiClient.claims.verify(adminClaimBtn.dataset.claimId, { claimStatus: status, handoverNotes });
          showToast('Claim status updated.', 'success');
          loadAdminDashboard();
        } catch (err) {
          showToast(err.message, 'error');
        }
      }
    });

    document.addEventListener('change', async (e) => {
      const sel = e.target.closest('.admin-status-select');
      if (sel) {
        try {
          await ApiClient.admin.updateItemStatus(sel.dataset.id, { status: sel.value });
          showToast('Item status updated.', 'success');
          loadAdminDashboard();
        } catch (err) {
          showToast(err.message, 'error');
          loadAdminDashboard();
        }
      }
    });

    $('adminFilterType').addEventListener('change', renderAdminDashboard);
    $('adminFilterStatus').addEventListener('change', renderAdminDashboard);
    $('btnRefreshAdmin').addEventListener('click', loadAdminDashboard);

    $('btnCloseModal').addEventListener('click', closeModal);
    $('itemModalBackdrop').addEventListener('click', (e) => {
      if (e.target === $('itemModalBackdrop')) closeModal();
    });
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') closeModal();
    });
  }

  // ---------- Boot ----------
  document.addEventListener('DOMContentLoaded', async () => {
    bindGlobalEvents();
    bindAuthEvents();
    bindReportEvents();
    await bootstrapSession();
    await loadHomeData();
  });
})();
