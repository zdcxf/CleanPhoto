/*
  ReviewViewModel
  - Maintains review state: currentIndex, deleteQueue, keptCount, deletedCount, canUndo
  - Supports undoing the most recent mark-as-delete or keep operation via an internal operation stack
  - Persists state across sessions using a pluggable storage (localStorage when available)
*/

class InMemoryStorage {
  constructor() {
    this._data = new Map();
  }
  getItem(key) {
    const v = this._data.get(key);
    return v === undefined ? null : v;
  }
  setItem(key, value) {
    this._data.set(key, value);
  }
  removeItem(key) {
    this._data.delete(key);
  }
}

function getDefaultStorage() {
  try {
    if (typeof window !== 'undefined' && window && window.localStorage) {
      // Test availability (may throw in private mode)
      const testKey = '__review_vm_test__';
      window.localStorage.setItem(testKey, '1');
      window.localStorage.removeItem(testKey);
      return window.localStorage;
    }
  } catch (_) {
    // ignore and fall back to memory storage
  }
  return new InMemoryStorage();
}

export class ReviewViewModel {
  constructor(options = {}) {
    const { items = [], storageKey = 'cleanphoto.review.state', storage } = options;

    this._items = Array.isArray(items) ? items.slice() : [];
    this._storageKey = storageKey;
    this._storage = storage || getDefaultStorage();

    // Internal state
    this.currentIndex = 0;
    this._deleteQueue = new Set();
    this.keptCount = 0;
    this.deletedCount = 0;
    this._opStack = [];

    // Try restore persisted state
    this._restore();
  }

  get items() {
    return this._items.slice();
  }

  set items(newItems) {
    this._items = Array.isArray(newItems) ? newItems.slice() : [];
    // Ensure currentIndex stays in range
    if (this.currentIndex >= this._items.length) {
      this.currentIndex = Math.max(0, this._items.length - 1);
    }
    this._persist();
  }

  // deleteQueue exposed as an array (unique, ordered by insertion)
  get deleteQueue() {
    return Array.from(this._deleteQueue);
  }

  // Whether an operation is available to undo
  get canUndo() {
    return this._opStack.length > 0;
  }

  // The current item under review (or null if out of range)
  get currentItem() {
    if (this.currentIndex < 0 || this.currentIndex >= this._items.length) return null;
    return this._items[this.currentIndex];
  }

  // Helper to build an ID for queueing; uses item.id if present, otherwise index
  _idForIndex(index) {
    const item = this._items[index];
    if (!item) return index;
    return (item && (item.id ?? item.key ?? item.uid)) ?? index;
  }

  // Mark current item as kept
  markKeep() {
    if (!this._hasCurrent()) return false;
    const index = this.currentIndex;
    const id = this._idForIndex(index);

    const op = { type: 'keep', index, id };

    // If this item was previously marked for deletion, unmark it
    if (this._deleteQueue.has(id)) {
      this._deleteQueue.delete(id);
      this.deletedCount = Math.max(0, this.deletedCount - 1);
    }

    this.keptCount += 1;
    this._opStack.push(op);

    // Advance to next item if possible
    this._advance();
    this._persist();
    return true;
  }

  // Mark current item as to be deleted
  markDelete() {
    if (!this._hasCurrent()) return false;
    const index = this.currentIndex;
    const id = this._idForIndex(index);

    const op = { type: 'delete', index, id };

    if (!this._deleteQueue.has(id)) {
      this._deleteQueue.add(id);
      this.deletedCount += 1;
    }

    this._opStack.push(op);

    // Advance to next item if possible
    this._advance();
    this._persist();
    return true;
  }

  // Undo the most recent operation (keep or delete)
  undo() {
    if (!this.canUndo) return false;
    const op = this._opStack.pop();
    if (!op) return false;

    if (op.type === 'delete') {
      if (this._deleteQueue.has(op.id)) {
        this._deleteQueue.delete(op.id);
        this.deletedCount = Math.max(0, this.deletedCount - 1);
      }
    } else if (op.type === 'keep') {
      this.keptCount = Math.max(0, this.keptCount - 1);
    }

    // Return focus to the affected index
    this.currentIndex = this._clampIndex(op.index);

    this._persist();
    return true;
  }

  // Finalize deletion: return the list of IDs to delete and clear the queue/counters
  deleteMarked() {
    const ids = Array.from(this._deleteQueue);
    this._deleteQueue.clear();
    this.deletedCount = 0;

    // Deletion is a terminal action; clear operations related to delete, but keep keep ops intact
    this._opStack = this._opStack.filter(op => op.type !== 'delete');

    this._persist();
    return ids;
  }

  // Move to a specific index
  goTo(index) {
    this.currentIndex = this._clampIndex(index);
    this._persist();
  }

  // Internal: advance index by 1 if possible, otherwise stay
  _advance() {
    if (this.currentIndex < this._items.length - 1) {
      this.currentIndex += 1;
    }
  }

  _hasCurrent() {
    return this._items.length > 0 && this.currentIndex >= 0 && this.currentIndex < this._items.length;
  }

  _clampIndex(idx) {
    if (this._items.length === 0) return 0;
    if (idx < 0) return 0;
    if (idx >= this._items.length) return this._items.length - 1;
    return idx;
  }

  // Persistence
  _persist() {
    const snapshot = {
      currentIndex: this.currentIndex,
      deleteQueue: Array.from(this._deleteQueue),
      keptCount: this.keptCount,
      deletedCount: this.deletedCount,
      opStack: this._opStack.slice(),
      itemsCount: this._items.length,
    };
    try {
      this._storage.setItem(this._storageKey, JSON.stringify(snapshot));
    } catch (_) {
      // ignore persistence errors
    }
  }

  _restore() {
    try {
      const raw = this._storage.getItem(this._storageKey);
      if (!raw) return;
      const snapshot = JSON.parse(raw);

      // Only restore if compatible
      if (snapshot && typeof snapshot === 'object') {
        this.currentIndex = typeof snapshot.currentIndex === 'number' ? snapshot.currentIndex : 0;
        this._deleteQueue = new Set(Array.isArray(snapshot.deleteQueue) ? snapshot.deleteQueue : []);
        this.keptCount = typeof snapshot.keptCount === 'number' ? snapshot.keptCount : 0;
        this.deletedCount = typeof snapshot.deletedCount === 'number' ? snapshot.deletedCount : this._deleteQueue.size;
        this._opStack = Array.isArray(snapshot.opStack) ? snapshot.opStack : [];
        // Clamp currentIndex
        this.currentIndex = this._clampIndex(this.currentIndex);
      }
    } catch (_) {
      // ignore restore errors
    }
  }
}

export default ReviewViewModel;

// CommonJS fallback exports (for environments that use require())
// This makes it easier for tests or Node scripts to import without ESM.
if (typeof module !== 'undefined' && module.exports) {
  module.exports = { ReviewViewModel };
}
