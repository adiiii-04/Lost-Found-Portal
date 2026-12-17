/**
 * Reusable UI component renderers (Cards, Badges, Timeline, Modal Content, Admin Rows).
 */
const Components = (() => {
  function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function typeBadge(reportType) {
    const isLost = reportType === 'LOST';
    return `<span class="badge ${isLost ? 'badge-lost' : 'badge-found'}">${isLost ? 'Lost' : 'Found'}</span>`;
  }

  function statusBadge(status) {
    if (status === 'CLAIM_PENDING') return '<span class="badge badge-claim-pending">Claim pending</span>';
    if (status === 'RECOVERED') return '<span class="badge badge-recovered">Recovered</span>';
    return '<span class="badge badge-open">Open</span>';
  }

  function claimStatusBadge(status) {
    if (status === 'VERIFIED') return '<span class="badge badge-open">Verified</span>';
    if (status === 'HANDED_OVER') return '<span class="badge badge-recovered">Handed over</span>';
    if (status === 'REJECTED') return '<span class="badge badge-lost">Rejected</span>';
    return '<span class="badge badge-claim-pending">Pending</span>';
  }

  function renderItemCard(item) {
    const imgMarkup = item.imageUrl
      ? `<img src="${escapeHtml(item.imageUrl)}" alt="${escapeHtml(item.title)}" loading="lazy" />`
      : `<div class="item-thumb-placeholder">No photo uploaded</div>`;

    const actionLabel = item.status === 'RECOVERED'
      ? 'View Record'
      : (item.reportType === 'FOUND' ? 'Inspect & Claim' : 'Inspect / Found It');

    return `
      <article class="item-card" data-item-id="${escapeHtml(item.id)}">
        <div class="item-thumb">
          ${imgMarkup}
          <div class="thumb-badges">
            ${typeBadge(item.reportType)}
            ${statusBadge(item.status)}
          </div>
        </div>
        <div class="item-body">
          <h3 class="item-title">${escapeHtml(item.title)}</h3>
          <div class="item-meta">
            <span>${escapeHtml(item.category)}</span>
            <span>&bull; ${escapeHtml(item.location)}</span>
            <span>&bull; ${escapeHtml(item.eventDate)}</span>
          </div>
          <p class="item-desc">${escapeHtml(item.description)}</p>
          <div class="item-footer">
            <span class="claim-pill">${item.claimCount || 0} claim${item.claimCount === 1 ? '' : 's'}</span>
            <button type="button" class="btn btn-outline btn-sm btn-inspect-item" data-id="${escapeHtml(item.id)}">
              ${actionLabel}
            </button>
          </div>
        </div>
      </article>
    `;
  }

  function renderItemModal(item, currentUser) {
    const imgUrl = item.imageUrl || '/assets/seed-items/placeholder.svg';
    const isRecovered = item.status === 'RECOVERED';
    const claims = item.claims || [];
    const history = item.statusHistory || [];
    const matches = item.potentialMatches || [];

    const matchesHtml = matches.length
      ? `
        <div class="modal-section">
          <h4>Potential Smart Matches (${matches.length})</h4>
          <div class="match-list">
            ${matches.map((m) => `
              <div class="match-item">
                <div>
                  <strong>${escapeHtml(m.title)}</strong> ${typeBadge(m.reportType)}
                  <div style="font-size:0.8rem;color:var(--text-muted)">
                    ${escapeHtml(m.location)} &bull; ${escapeHtml(m.eventDate)} &bull; ${escapeHtml(m.matchReason)} (${m.matchScore}% match)
                  </div>
                </div>
                <button type="button" class="btn btn-outline btn-sm btn-open-match" data-id="${escapeHtml(m.itemId)}">Open</button>
              </div>
            `).join('')}
          </div>
        </div>
      `
      : '';

    const claimsHtml = claims.length
      ? claims.map((c) => {
          if (c.masked) {
            return `
              <div class="claim-row-card">
                <div>
                  <strong>Claim submitted by ${escapeHtml(c.claimantName || 'Campus User')}</strong>
                  <div style="font-size:0.82rem;color:var(--text-muted)">Submitted ${escapeHtml(c.createdAt)} (Proof visible to reporter/staff)</div>
                </div>
                ${claimStatusBadge(c.claimStatus)}
              </div>
            `;
          }
          const canAct = item.canManageClaims && (c.claimStatus === 'PENDING' || c.claimStatus === 'VERIFIED');
          return `
            <div class="claim-row-card">
              <div style="flex:1;min-width:240px;">
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:6px;">
                  <strong>${escapeHtml(c.claimantName || 'Claimant')}</strong>
                  <span style="font-size:0.8rem;color:var(--text-muted)">${escapeHtml(c.claimantEmail || '')} ${c.claimantDepartment ? '· ' + escapeHtml(c.claimantDepartment) : ''}</span>
                  ${claimStatusBadge(c.claimStatus)}
                </div>
                <p style="margin:0 0 6px;font-size:0.88rem;"><strong>Proof:</strong> ${escapeHtml(c.proofDetails)}</p>
                ${c.contactNote ? `<p style="margin:0 0 6px;font-size:0.84rem;color:var(--text-muted);"><strong>Coordination:</strong> ${escapeHtml(c.contactNote)}</p>` : ''}
                ${c.handoverNotes ? `<p style="margin:0;font-size:0.84rem;color:#065f46;"><strong>Handover Notes:</strong> ${escapeHtml(c.handoverNotes)}</p>` : ''}
              </div>
              ${canAct ? `
                <div style="display:flex;flex-direction:column;gap:6px;min-width:210px;">
                  <input type="text" class="handover-note-input" data-claim-id="${escapeHtml(c.id)}" placeholder="Verification / handover note..." />
                  <div style="display:flex;gap:6px;flex-wrap:wrap;">
                    ${c.claimStatus === 'PENDING' ? `<button type="button" class="btn btn-outline btn-sm btn-claim-action" data-claim-id="${escapeHtml(c.id)}" data-status="VERIFIED">Verify</button>` : ''}
                    <button type="button" class="btn btn-success btn-sm btn-claim-action" data-claim-id="${escapeHtml(c.id)}" data-status="HANDED_OVER">Mark Handed Over</button>
                    <button type="button" class="btn btn-danger-soft btn-sm btn-claim-action" data-claim-id="${escapeHtml(c.id)}" data-status="REJECTED">Reject</button>
                  </div>
                </div>
              ` : ''}
            </div>
          `;
        }).join('')
      : '<p style="color:var(--text-muted);font-size:0.88rem;">No claims submitted yet.</p>';

    const claimFormHtml = !isRecovered
      ? (currentUser
          ? `
            <form id="modalClaimForm" data-item-id="${escapeHtml(item.id)}" style="margin-top:12px;">
              <div class="form-group">
                <label for="claimProofInput">Ownership Proof / Identifying Details *</label>
                <textarea id="claimProofInput" rows="2" placeholder="Describe unique marks, contents, serial/enrollment details, or where/when you lost/found it..." required></textarea>
              </div>
              <div class="form-group">
                <label for="claimContactInput">Handover Coordination Note</label>
                <input type="text" id="claimContactInput" placeholder="e.g., Available near Library Desk between 1:00 - 2:00 PM" />
              </div>
              <div class="form-alert hidden" id="claimFormAlert"></div>
              <button type="submit" class="btn btn-primary">Submit Claim Request</button>
            </form>
          `
          : `
            <div class="notice-banner" style="margin-top:12px;">
              <span>Log in with your college email to submit an ownership claim on this item.</span>
              <button type="button" class="btn btn-primary btn-sm" id="btnModalGoLogin">Log In</button>
            </div>
          `)
      : `<div class="form-alert success" style="margin-top:12px;">This item has been verified and returned to its rightful owner.</div>`;

    return `
      <div class="modal-hero">
        <img class="modal-img" src="${escapeHtml(imgUrl)}" alt="${escapeHtml(item.title)}" />
        <div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
            ${typeBadge(item.reportType)}
            ${statusBadge(item.status)}
            <span class="badge badge-neutral">${escapeHtml(item.category)}</span>
          </div>
          <h2 id="modalItemTitle" style="margin:0 0 8px;">${escapeHtml(item.title)}</h2>
          <p style="margin:0 0 10px;font-size:0.92rem;color:var(--text-muted);">
            <strong>Location:</strong> ${escapeHtml(item.location)} &nbsp;|&nbsp;
            <strong>Date:</strong> ${escapeHtml(item.eventDate)}
          </p>
          <p style="margin:0 0 10px;font-size:0.94rem;">${escapeHtml(item.description)}</p>
          ${item.distinguishingMarks ? `<p style="margin:0 0 8px;font-size:0.88rem;"><strong>Distinguishing Marks:</strong> ${escapeHtml(item.distinguishingMarks)}</p>` : ''}
          <p style="margin:0;font-size:0.84rem;color:var(--text-muted);">
            Reported by <strong>${escapeHtml(item.reporterName || 'Campus Member')}</strong>
            ${item.reporterDepartment ? `(${escapeHtml(item.reporterDepartment)})` : ''}
            ${item.qrTagCode ? ` &bull; Tag: <code>${escapeHtml(item.qrTagCode)}</code>` : ''}
          </p>
        </div>
      </div>

      <div class="modal-section">
        <h4>Claim &amp; Ownership Verification</h4>
        ${claimFormHtml}
        <div class="claims-stack" style="margin-top:14px;">
          ${claimsHtml}
        </div>
      </div>

      ${matchesHtml}

      <div class="modal-section">
        <h4>Recovery Status Timeline</h4>
        <ul class="timeline">
          ${history.map((h) => `
            <li>
              <strong>${escapeHtml(h.newStatus.replace('_', ' '))}</strong> — ${escapeHtml(h.note || '')}
              <small>${escapeHtml(h.createdAt)} ${h.changedByName ? 'by ' + escapeHtml(h.changedByName) : ''}</small>
            </li>
          `).join('')}
        </ul>
      </div>
    `;
  }

  return {
    escapeHtml,
    typeBadge,
    statusBadge,
    claimStatusBadge,
    renderItemCard,
    renderItemModal
  };
})();
