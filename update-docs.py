#!/usr/bin/env python3
"""
update-docs.py
Regenerates docs/studysync-backend-full-source.md and updates
the "last updated" date in docs/STUDYSYNC_CONTEXT.md.

Usage (from project root):
    python update-docs.py
"""

import os
import re
from datetime import date
from pathlib import Path

# ── paths ─────────────────────────────────────────────────────
PROJECT_ROOT  = Path(__file__).parent
DOCS_DIR      = PROJECT_ROOT / "docs"
SRC_ROOT      = PROJECT_ROOT / "src" / "main" / "java" / "com" / "studysync"
POM_FILE      = PROJECT_ROOT / "pom.xml"
APP_PROPS     = PROJECT_ROOT / "src" / "main" / "resources" / "application.properties"
MIGRATION_DIR = PROJECT_ROOT / "src" / "main" / "resources" / "db" / "migration"
FULL_SOURCE   = DOCS_DIR / "studysync-backend-full-source.md"
CONTEXT_MD    = DOCS_DIR / "STUDYSYNC_CONTEXT.md"
TODAY         = date.today().strftime("%Y-%m-%d")

# ── build ASCII directory tree ────────────────────────────────
def build_tree(path: Path, prefix: str = "") -> list[str]:
    items = sorted(path.iterdir(), key=lambda p: (p.is_file(), p.name))
    lines = []
    for i, item in enumerate(items):
        is_last = (i == len(items) - 1)
        branch   = "\u2514\u2500\u2500 " if is_last else "\u251C\u2500\u2500 "
        child_pfx = "    "           if is_last else "\u2502   "
        lines.append(f"{prefix}{branch}{item.name}")
        if item.is_dir():
            lines.extend(build_tree(item, prefix + child_pfx))
    return lines

# ── helpers ───────────────────────────────────────────────────
def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")

def section(title: str, lang: str, content: str) -> str:
    return f"### `{title}`\n\n```{lang}\n{content.rstrip()}\n```\n\n"

# ── main ──────────────────────────────────────────────────────
def main():
    print("[1/4] Building directory tree...")
    tree_lines = build_tree(SRC_ROOT)
    tree_text  = "com/studysync/\n" + "\n".join(tree_lines)

    print("[2/4] Scanning Java files...")
    java_files = sorted(SRC_ROOT.rglob("*.java"),
                        key=lambda p: str(p.relative_to(SRC_ROOT)))

    print(f"[3/4] Generating {FULL_SOURCE} ...")
    parts = []

    parts.append(f"# StudySync Backend \u2014 \u041f\u043e\u043b\u043d\u043e\u0435 \u0441\u043e\u0434\u0435\u0440\u0436\u0438\u043c\u043e\u0435 \u0438\u0441\u0445\u043e\u0434\u043d\u044b\u0445 \u0444\u0430\u0439\u043b\u043e\u0432\n")
    parts.append(f"> \u041f\u043e\u0441\u043b\u0435\u0434\u043d\u0435\u0435 \u043e\u0431\u043d\u043e\u0432\u043b\u0435\u043d\u0438\u0435: {TODAY}\n")
    parts.append("---\n")
    parts.append(f"## \u0414\u0435\u0440\u0435\u0432\u043e \u0434\u0438\u0440\u0435\u043a\u0442\u043e\u0440\u0438\u0439 `src/main/java/com/studysync/`\n\n```\n{tree_text}\n```\n")
    parts.append("---\n")

    # pom.xml
    if POM_FILE.exists():
        parts.append(f"## 1. `pom.xml`\n\n```xml\n{read(POM_FILE).rstrip()}\n```\n\n---\n")

    # application.properties
    if APP_PROPS.exists():
        parts.append(f"## 2. `application.properties`\n\n```properties\n{read(APP_PROPS).rstrip()}\n```\n\n---\n")

    # SQL migrations
    if MIGRATION_DIR.exists():
        sql_files = sorted(MIGRATION_DIR.glob("*.sql"), key=lambda p: p.name)
        if sql_files:
            parts.append("## 3. SQL-\u043c\u0438\u0433\u0440\u0430\u0446\u0438\u0438\n")
            for sql in sql_files:
                parts.append(f"### `{sql.name}`\n\n```sql\n{read(sql).rstrip()}\n```\n")
            parts.append("---\n")

    # Java sources
    parts.append("## 4. Java-\u0438\u0441\u0445\u043e\u0434\u043d\u0438\u043a\u0438\n")
    for java in java_files:
        rel = java.relative_to(SRC_ROOT).as_posix()
        parts.append(f"### `{rel}`\n\n```java\n{read(java).rstrip()}\n```\n")

    FULL_SOURCE.write_text("\n".join(parts), encoding="utf-8")
    print(f"  OK: studysync-backend-full-source.md updated ({len(java_files)} Java files)")

    # Update date in STUDYSYNC_CONTEXT.md
    print("[4/4] Updating date in STUDYSYNC_CONTEXT.md...")
    if CONTEXT_MD.exists():
        ctx = read(CONTEXT_MD)
        ctx = re.sub(
            r"\u041f\u043e\u0441\u043b\u0435\u0434\u043d\u0435\u0435 \u043e\u0431\u043d\u043e\u0432\u043b\u0435\u043d\u0438\u0435: \d{4}-\d{2}-\d{2}",
            f"\u041f\u043e\u0441\u043b\u0435\u0434\u043d\u0435\u0435 \u043e\u0431\u043d\u043e\u0432\u043b\u0435\u043d\u0438\u0435: {TODAY}",
            ctx
        )
        CONTEXT_MD.write_text(ctx, encoding="utf-8")
        print("  OK: STUDYSYNC_CONTEXT.md updated")

    print("\nDone! Documentation updated successfully.")

if __name__ == "__main__":
    main()

