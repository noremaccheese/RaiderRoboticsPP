#!/usr/bin/env python3
"""Shared helpers for the tools/check_*.py source checks.

Strip comments without shifting offsets, turn an offset into a
line/column, and print a violation with its source line and a caret.
"""

import os
import re
from collections import namedtuple
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent

# One reported problem. width is the caret length under the offending token; line 0
# means "no source location" (a tooling problem rather than a code problem).
Violation = namedtuple("Violation", "path line col width rule message hint")


def strip_comments(src):
    """Blank out comment bodies, preserving length so offsets stay valid.

    Comments become spaces (newlines kept, so line numbers hold). String and char
    literals are left intact, including their quotes, so a scanner can still find
    literal arguments -- but a '//' or '/*' inside a string will not start a comment.
    """
    out = []
    i, n = 0, len(src)
    while i < n:
        c = src[i]
        two = src[i : i + 2]
        if two == "//":
            while i < n and src[i] != "\n":
                out.append(" ")
                i += 1
        elif two == "/*":
            while i < n and src[i : i + 2] != "*/":
                out.append("\n" if src[i] == "\n" else " ")
                i += 1
            out.append("  ")
            i += 2
        elif c in "\"'":
            quote = c
            out.append(c)
            i += 1
            while i < n and src[i] != quote:
                if src[i] == "\\":
                    out.append(src[i : i + 2])
                    i += 2
                    continue
                out.append(src[i])
                i += 1
            if i < n:
                out.append(quote)
                i += 1
        else:
            out.append(c)
            i += 1
    return "".join(out)


def balanced(src, open_paren):
    """The substring from open_paren through its matching ')', or '' if unbalanced.

    Skips over string literals so a paren inside a string does not throw off the count.
    """
    depth = 0
    i = open_paren
    while i < len(src):
        c = src[i]
        if c == "(":
            depth += 1
        elif c == ")":
            depth -= 1
            if depth == 0:
                return src[open_paren : i + 1]
        elif c in "\"'":
            quote = c
            i += 1
            while i < len(src) and src[i] != quote:
                i += 2 if src[i] == "\\" else 1
        i += 1
    return ""


def line_col(text, offset):
    """1-based (line, column) for a character offset."""
    line = text.count("\n", 0, offset) + 1
    col = offset - (text.rfind("\n", 0, offset) + 1) + 1
    return line, col


def find_all(text, needle):
    offsets, start = [], 0
    while True:
        i = text.find(needle, start)
        if i < 0:
            return offsets
        offsets.append(i)
        start = i + 1


_source_cache = {}


def source_line(path, line):
    """The raw text of a 1-based line in a repo-relative file, or None."""
    key = str(path)
    if key not in _source_cache:
        try:
            _source_cache[key] = (REPO_ROOT / path).read_text(
                encoding="utf-8", errors="replace").splitlines()
        except OSError:
            _source_cache[key] = None
    lines = _source_cache[key]
    if lines is None:
        return None
    return lines[line - 1] if 0 < line <= len(lines) else None


def print_source(path, line, col, width, indent="  "):
    """Print a source line with a caret under the offending token."""
    text = source_line(path, line)
    if text is None:
        return
    gutter = f"{line:>6} | "
    print(f"{gutter}{text.rstrip()}")
    print(f"{' ' * (len(gutter) + col - 1)}{'^' * max(width, 1)}")


def github_annotations(violations):
    """Emit ::error annotations when running under GitHub Actions.

    Printed in addition to human output, never instead of it, so the CI log stays
    readable on its own while GitHub also marks up the PR diff.
    """
    if not os.environ.get("GITHUB_ACTIONS"):
        return
    print()
    for v in violations:
        loc = f"file={v.path}"
        if v.line:
            loc += f",line={v.line},col={v.col}"
        hint = f" ({v.hint})" if v.hint else ""
        print(f"::error {loc}::{v.message}{hint}")
