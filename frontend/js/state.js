/**
 * Lightweight client-side application state store.
 */
const AppState = {
  currentUser: null,
  currentView: 'home',
  items: [],
  metrics: {
    totalItems: 0,
    lostReports: 0,
    foundReports: 0,
    openItems: 0,
    claimPendingItems: 0,
    recoveredItems: 0,
    totalClaims: 0,
    pendingClaims: 0
  },
  pendingPhoto: null, // { fileName, mimeType, imageData }
  adminData: { items: [], claims: [], metrics: {} }
};
