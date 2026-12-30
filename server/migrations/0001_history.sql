-- Time per target and quarter of an hour. bucket = Unix seconds / 900.
CREATE TABLE usage (
  bucket INTEGER NOT NULL,
  target TEXT NOT NULL,
  seconds INTEGER NOT NULL,
  PRIMARY KEY (bucket, target)
) STRICT, WITHOUT ROWID;

CREATE TABLE unlocks (
  bucket INTEGER PRIMARY KEY,
  count INTEGER NOT NULL
) STRICT;

CREATE TABLE blocks (
  at INTEGER NOT NULL,
  target TEXT NOT NULL,
  reason TEXT NOT NULL,
  PRIMARY KEY (at, target)
) STRICT, WITHOUT ROWID;

CREATE TABLE app_names (
  package TEXT PRIMARY KEY,
  label TEXT NOT NULL
) STRICT, WITHOUT ROWID;

-- The latest word from the one phone this server belongs to.
CREATE TABLE phone (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  time_zone TEXT NOT NULL,
  rules TEXT,
  guard TEXT,
  guard_seen_at INTEGER,
  synced_at INTEGER NOT NULL
) STRICT;
