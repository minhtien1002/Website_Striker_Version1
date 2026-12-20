  <template>
    <div v-if="showPageInfo || (actions && actions.length > 0)" class="breadcrumb-container">
      <div v-if="showPageInfo" class="page-info">
        <div class="page-header">
          <div class="page-heading-row">
            <div class="page-title-section">
              <h1 class="page-title" :aria-label="pageTitle">
                <template v-if="pageTitleParts">
                  <span>{{ pageTitleParts.prefix }}</span><em>{{ pageTitleParts.accent }}</em>
                </template>
                <template v-else>{{ pageTitle }}</template>
              </h1>
              <p v-if="pageDescription" class="page-description">{{ pageDescription }}</p>
            </div>
            <div v-if="actions && actions.length > 0" class="breadcrumb-actions">
              <button
                v-for="(action, index) in actions"
                :key="index"
                @click="action.handler"
                :class="['action-btn', action.type || 'default']"
                :disabled="action.disabled"
              >
                <iconify-icon v-if="action.icon" :icon="action.icon" class="action-icon"></iconify-icon>
                <span class="action-text">{{ action.label }}</span>
              </button>
            </div>
          </div>
          <div v-if="pageStats && pageStats.length > 0" class="page-stats">
            <div
              v-for="(stat, index) in pageStats"
              :key="index"
              class="stat-item"
            >
              <iconify-icon v-if="stat.icon" :icon="stat.icon" class="stat-icon"></iconify-icon>
              <div class="stat-content">
                <span class="stat-value">{{ stat.value }}</span>
                <span class="stat-label">{{ stat.label }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-else-if="actions && actions.length > 0" class="breadcrumb-content">
        <div class="breadcrumb-actions">
          <button
            v-for="(action, index) in actions"
            :key="index"
            @click="action.handler"
            :class="['action-btn', action.type || 'default']"
            :disabled="action.disabled"
          >
            <iconify-icon v-if="action.icon" :icon="action.icon" class="action-icon"></iconify-icon>
            <span class="action-text">{{ action.label }}</span>
          </button>
        </div>
      </div>
    </div>
  </template>
  
  <script>
  export default {
    name: 'Breadcrumb',
    props: {
      // Breadcrumb items
      items: {
        type: Array,
        default: () => []
      },
      // Page actions (buttons)
      actions: {
        type: Array,
        default: () => []
      },
      // Show extended page info
      showPageInfo: {
        type: Boolean,
        default: false
      },
      // Page title
      pageTitle: {
        type: String,
        default: ''
      },
      pageTitleAccent: {
        type: String,
        default: ''
      },
      // Page description
      pageDescription: {
        type: String,
        default: ''
      },
      // Page icon
      pageIcon: {
        type: String,
        default: ''
      },
      // Page statistics
      pageStats: {
        type: Array,
        default: () => []
      }
    },
    computed: {
      breadcrumbItems() {
        return this.items || []
      },
      pageTitleParts() {
        if (!this.pageTitle || !this.pageTitleAccent) return null
        const start = this.pageTitle.lastIndexOf(this.pageTitleAccent)
        if (start < 0) return null
        return {
          prefix: this.pageTitle.slice(0, start).trimEnd(),
          accent: this.pageTitle.slice(start)
        }
      }
    }
  }
  </script>
  
  <style scoped>
  .breadcrumb-container {
    background: linear-gradient(135deg, rgba(255, 255, 255, 0.95) 0%, rgba(248, 250, 252, 0.95) 100%);
    backdrop-filter: blur(20px);
    -webkit-backdrop-filter: blur(20px);
    border-radius: 16px;
    border: 1px solid rgba(226, 232, 240, 0.8);
    box-shadow: 
      0 10px 25px rgba(0, 0, 0, 0.08),
      0 0 0 1px rgba(255, 255, 255, 0.1);
    margin-bottom: 24px;
    overflow: hidden;
  }
  
  .breadcrumb-content {
    padding: 16px 24px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 16px;
  }
  
  /* Breadcrumb Navigation */
  .breadcrumb-nav {
    flex: 1;
    min-width: 0;
  }
  
  .breadcrumb-list {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin: 0;
    padding: 0;
    list-style: none;
  }
  
  .breadcrumb-item {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  
  .breadcrumb-separator {
    color: #94a3b8;
    font-size: 14px;
    flex-shrink: 0;
  }
  
  .breadcrumb-link {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 6px 10px;
    border-radius: 8px;
    text-decoration: none;
    color: #64748b;
    font-size: 14px;
    font-weight: 500;
    transition: all 0.2s ease;
    white-space: nowrap;
  }
  
  .breadcrumb-link:hover {
    background: rgba(255, 59, 24, 0.08);
    color: #ff3b18;
    transform: translateY(-1px);
  }
  
  .breadcrumb-link.home-link {
    color: #ff3b18;
  }
  
  .breadcrumb-current {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 6px 10px;
    color: #1a202c;
    font-size: 14px;
    font-weight: 600;
    white-space: nowrap;
  }
  
  .breadcrumb-text {
    flex-shrink: 0;
  }
  
  /* Actions */
  .breadcrumb-actions {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;
    flex: 0 0 auto;
    justify-content: flex-end;
  }
  
  .action-btn {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 16px;
    border-radius: 8px;
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;
    transition: all 0.2s ease;
    border: none;
    white-space: nowrap;
    flex: 0 0 auto;
  }
  
  .action-btn.default {
    background: rgba(255, 59, 24, 0.1);
    color: #ff3b18;
    border: 1px solid rgba(255, 59, 24, 0.2);
  }
  
  .action-btn.default:hover:not(:disabled) {
    background: rgba(255, 59, 24, 0.15);
    transform: translateY(-1px);
  }
  
  .action-btn.primary {
    background: #ff3b18;
    color: white;
    border: 1px solid #ff3b18;
  }
  
  .action-btn.primary:hover:not(:disabled) {
    background: #c92c10;
    transform: translateY(-1px);
  }
  
  .action-btn.success {
    background: #28a745;
    color: white;
    border: 1px solid #28a745;
  }
  
  .action-btn.success:hover:not(:disabled) {
    background: #1e7e34;
    transform: translateY(-1px);
  }
  
  .action-btn.warning {
    background: #ffc107;
    color: #212529;
    border: 1px solid #ffc107;
  }
  
  .action-btn.warning:hover:not(:disabled) {
    background: #e0a800;
    transform: translateY(-1px);
  }
  
  .action-btn.danger {
    background: #dc3545;
    color: white;
    border: 1px solid #dc3545;
  }
  
  .action-btn.danger:hover:not(:disabled) {
    background: #c82333;
    transform: translateY(-1px);
  }
  
  .action-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }
  
  .action-icon {
    font-size: 16px;
  }
  
  /* Page Info Section */
  .page-info {
    border-top: 1px solid rgba(226, 232, 240, 0.5);
    background: rgba(248, 250, 252, 0.5);
  }
  
  .page-header {
    padding: 20px 24px;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 20px;
  }
  
  .page-title-section {
    flex: 1;
    min-width: 260px;
  }
  
  .page-title {
    display: flex;
    align-items: center;
    gap: 12px;
    margin: 0 0 8px 0;
    font-size: 1.75rem;
    font-weight: 700;
    color: #1a202c;
  }
  
  .page-title-icon {
    font-size: 2rem;
    color: #ff3b18;
  }
  
  .page-description {
    margin: 0;
    color: #64748b;
    font-size: 1rem;
    line-height: 1.5;
  }
  
  .page-stats {
    display: flex;
    gap: 24px;
    flex-wrap: wrap;
    justify-content: flex-end;
  }
  
  .stat-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 12px 16px;
    background: rgba(255, 255, 255, 0.8);
    border-radius: 12px;
    border: 1px solid rgba(226, 232, 240, 0.5);
  }
  
  .stat-icon {
    font-size: 20px;
    color: #ff3b18;
  }
  
  .stat-content {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  
  .stat-value {
    font-size: 1.1rem;
    font-weight: 600;
    color: #1a202c;
  }
  
  .stat-label {
    font-size: 0.8rem;
    color: #64748b;
    font-weight: 500;
  }
  
  /* Dark Theme */
  .dark .breadcrumb-container {
    background: linear-gradient(135deg, rgba(30, 41, 59, 0.95) 0%, rgba(15, 23, 42, 0.95) 100%);
    border: 1px solid rgba(71, 85, 105, 0.5);
    box-shadow: 
      0 10px 25px rgba(0, 0, 0, 0.3),
      0 0 0 1px rgba(255, 255, 255, 0.05);
  }
  
  .dark .breadcrumb-link {
    color: #94a3b8;
  }
  
  .dark .breadcrumb-link:hover {
    background: rgba(66, 179, 255, 0.1);
    color: #66b3ff;
  }
  
  .dark .breadcrumb-link.home-link {
    color: #66b3ff;
  }
  
  .dark .breadcrumb-current {
    color: #f1f5f9;
  }
  
  .dark .breadcrumb-separator {
    color: #64748b;
  }
  
  .dark .action-btn.default {
    background: rgba(66, 179, 255, 0.15);
    color: #66b3ff;
    border: 1px solid rgba(66, 179, 255, 0.3);
  }
  
  .dark .action-btn.default:hover:not(:disabled) {
    background: rgba(66, 179, 255, 0.2);
  }
  
  .dark .page-info {
    background: rgba(15, 23, 42, 0.5);
    border-top: 1px solid rgba(71, 85, 105, 0.3);
  }
  
  .dark .page-title {
    color: #f1f5f9;
  }
  
  .dark .page-title-icon {
    color: #66b3ff;
  }
  
  .dark .page-description {
    color: #94a3b8;
  }
  
  .dark .stat-item {
    background: rgba(30, 41, 59, 0.8);
    border: 1px solid rgba(71, 85, 105, 0.3);
  }
  
  .dark .stat-icon {
    color: #66b3ff;
  }
  
  .dark .stat-value {
    color: #f1f5f9;
  }
  
  .dark .stat-label {
    color: #94a3b8;
  }
  
  /* Responsive Design */
  @media (max-width: 1200px) {
    .breadcrumb-content {
      align-items: flex-start;
    }

    .breadcrumb-nav,
    .breadcrumb-actions {
      flex-basis: 100%;
    }

    .page-header {
      flex-direction: column;
    }

    .page-stats {
      width: 100%;
      justify-content: flex-start;
    }
  }

  @media (max-width: 768px) {
    .breadcrumb-content {
      padding: 12px 16px;
      flex-direction: column;
      align-items: stretch;
    }
  
    .breadcrumb-list {
      overflow-x: auto;
      -webkit-overflow-scrolling: touch;
      padding: 4px 0;
    }
  
    .breadcrumb-list::-webkit-scrollbar {
      height: 2px;
    }
  
    .breadcrumb-list::-webkit-scrollbar-track {
      background: transparent;
    }
  
    .breadcrumb-list::-webkit-scrollbar-thumb {
      background: rgba(148, 163, 184, 0.3);
      border-radius: 1px;
    }
  
    .breadcrumb-actions {
      width: 100%;
      justify-content: flex-end;
    }
  
    .action-btn {
      padding: 6px 12px;
      font-size: 13px;
    }
  
    .page-header {
      padding: 16px;
      flex-direction: column;
      gap: 16px;
    }
  
    .page-title {
      font-size: 1.5rem;
    }
  
    .page-stats {
      align-self: stretch;
      justify-content: space-between;
    }
  
    .stat-item {
      flex: 1;
      min-width: 0;
      justify-content: center;
      text-align: center;
    }
  }
  
  @media (max-width: 480px) {
    .breadcrumb-content {
      padding: 10px 12px;
    }
  
    .breadcrumb-text {
      display: none;
    }
  
    .breadcrumb-link.home-link .breadcrumb-text,
    .breadcrumb-current .breadcrumb-text {
      display: inline;
    }
  
    .page-stats {
      flex-direction: column;
      gap: 8px;
    }
  
    .stat-item {
      min-width: auto;
    }
  
    .action-btn .action-text {
      display: none;
    }
  
    .action-btn {
      min-width: 40px;
      padding: 8px;
      justify-content: center;
    }
  }

  /* Shared admin page-heading system. Keep titles, actions and KPIs
     visually consistent across list, report and workflow screens. */
  .breadcrumb-container {
    margin-bottom: 20px;
    border: 1px solid var(--striker-line, #e7e5e4);
    border-radius: 8px;
    background: var(--striker-surface, #fff);
    box-shadow: 0 2px 12px rgb(28 25 23 / 4%);
    backdrop-filter: none;
  }

  .breadcrumb-content {
    min-height: 0;
    padding: 12px 20px 0;
    gap: 10px 18px;
    justify-content: flex-end;
  }

  .breadcrumb-list { gap: 4px; }
  .breadcrumb-item { gap: 4px; }
  .breadcrumb-item + .breadcrumb-item::before {
    content: '/';
    margin: 0 6px 0 2px;
    color: #a8a29e;
    font-size: 14px;
  }

  .breadcrumb-link,
  .breadcrumb-current {
    min-height: 34px;
    padding: 5px 8px;
    border-radius: 5px;
    font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif);
    font-size: .84rem;
  }

  .breadcrumb-link { color: #756b62; }
  .breadcrumb-link:hover { background: #f8efed; color: var(--striker-accent, #a8372a); transform: none; }
  .breadcrumb-link.home-link { color: var(--striker-accent, #a8372a); }
  .breadcrumb-current { color: var(--striker-ink, #1c1917); font-weight: 600; }

  .breadcrumb-actions { gap: 8px; }
  .action-btn {
    min-height: 40px;
    justify-content: center;
    padding: 8px 14px;
    border: 1px solid var(--striker-line, #e7e5e4);
    border-radius: 5px;
    font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif);
    font-size: .84rem;
    font-weight: 600;
    box-shadow: none;
  }
  .action-btn.default { background: #fff; color: #514941; border-color: #e8e2dc; }
  .action-btn.default:hover:not(:disabled) { background: #faf8f6; border-color: #d6cec6; transform: none; }
  .action-btn.primary { background: var(--striker-ink, #1c1917); color: #fff; border-color: var(--striker-ink, #1c1917); }
  .action-btn.primary:hover:not(:disabled) { background: var(--striker-accent, #a8372a); border-color: var(--striker-accent, #a8372a); transform: none; }
  .action-icon { font-size: 16px; }

  .page-info { border-top: 0; background: #fff; }
  .page-header { align-items: center; gap: 18px; padding: 18px 22px; }
  .page-title-section { min-width: 240px; }
  .page-title { gap: 10px; margin-bottom: 5px; color: var(--striker-ink, #1c1917); }
  .page-title-icon { color: var(--striker-accent, #a8372a); font-size: 1.55rem; }
  .page-description { color: #756b62; font-size: .88rem; line-height: 1.5; }
  .page-stats { gap: 8px; }
  .stat-item { min-width: 132px; gap: 9px; padding: 9px 11px; border: 1px solid #e8e2dc; border-radius: 6px; background: #fff; }
  .stat-icon { color: var(--striker-accent, #a8372a); font-size: 17px; }
  .stat-content { gap: 1px; }
  .stat-value { color: var(--striker-ink, #1c1917); font-size: .98rem; font-weight: 650; line-height: 1.25; }
  .stat-label { color: #756b62; font-size: .72rem; line-height: 1.3; }

  .dark .breadcrumb-container { border-color: #374151; background: #1e293b; box-shadow: 0 2px 12px rgb(0 0 0 / 16%); }
  .dark .action-btn.default { border-color: #475569; background: #273449; color: #e2e8f0; }
  .dark .action-btn.default:hover:not(:disabled) { background: #334155; }
  .dark .action-btn.primary { border-color: #a8372a; background: #a8372a; color: #fff; }
  .dark .action-btn.primary:hover:not(:disabled) { border-color: #c44c3d; background: #c44c3d; }
  .dark .page-info { border-color: #374151; background: #1e293b; }
  .dark .page-title { color: #f1f5f9; }
  .dark .page-title-icon, .dark .stat-icon { color: #fca59a; }
  .dark .page-description, .dark .stat-label { color: #cbd5e1; }
  .dark .stat-item { border-color: #374151; background: #273449; }
  .dark .stat-value { color: #f8fafc; }

  @media (max-width: 480px) {
    .breadcrumb-content { padding: 10px 12px; }
    .breadcrumb-actions { justify-content: flex-start; }
    .action-btn { min-width: 0; min-height: 38px; padding: 7px 9px; font-size: .76rem; }
    .action-btn .action-text { display: inline; }
    .page-header { padding: 15px; }
    .page-stats { flex-direction: row; justify-content: flex-start; }
    .stat-item { flex: 1 1 125px; }
  }
  </style>
