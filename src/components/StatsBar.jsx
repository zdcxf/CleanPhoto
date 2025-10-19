import React from 'react';

export function StatsBar({ keptCount = 0, deletedCount = 0, onDelete = () => {}, className = '' }) {
  const canDelete = deletedCount > 0;
  return (
    <div className={`stats-bar ${className}`} style={styles.bar}>
      <div style={styles.counts}>
        <span style={styles.countBadge} title="已保留">
          已保留 {keptCount}
        </span>
        <span style={{ ...styles.countBadge, ...styles.danger }} title="待删除">
          待删除 {deletedCount}
        </span>
      </div>
      <button
        style={{ ...styles.button, ...(canDelete ? styles.buttonDanger : styles.buttonDisabled) }}
        onClick={onDelete}
        disabled={!canDelete}
        aria-disabled={!canDelete}
      >
        删除{deletedCount}张
      </button>
    </div>
  );
}

const styles = {
  bar: {
    position: 'fixed',
    left: 0,
    right: 0,
    bottom: 0,
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    padding: '10px 16px',
    background: 'rgba(0,0,0,0.75)',
    color: '#fff',
    backdropFilter: 'blur(8px)',
    zIndex: 1000,
  },
  counts: { display: 'flex', gap: 12, fontSize: 14 },
  countBadge: {
    padding: '4px 8px',
    background: 'rgba(255,255,255,0.12)',
    borderRadius: 6,
  },
  danger: { background: 'rgba(255,64,64,0.25)' },
  button: {
    padding: '8px 12px',
    fontWeight: 600,
    borderRadius: 6,
    border: 'none',
    cursor: 'pointer',
  },
  buttonDanger: { background: '#e53935', color: '#fff' },
  buttonDisabled: { background: '#555', color: '#999', cursor: 'not-allowed' },
};

export default StatsBar;

// CommonJS fallback
if (typeof module !== 'undefined' && module.exports) {
  module.exports = { StatsBar };
}
