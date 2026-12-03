#!/usr/bin/env python3
"""Backend (Spring) ile frontend (React) arasındaki REST ve STOMP sözleşmesini statik olarak karşılaştırır.

Kullanım (repo kökünden):
    python3 .claude/skills/api-contract-check/scripts/check_contract.py [--list] [--root PATH]

Çıkış kodu: uyuşmazlık varsa 1, yoksa 0.
"""
import argparse
import re
import sys
from pathlib import Path

HTTP_METHODS = ("get", "post", "put", "delete", "patch")
STOMP_PREFIXES = ("/app/", "/topic/", "/queue/", "/user/")

STRING_LIT = r"""(?P<q>['"`])(?P<s>(?:\\.|(?!(?P=q)).)*?)(?P=q)"""


def norm_path(p: str) -> str:
    """Yol parametrelerini '*' yapar, query'yi atar, sondaki '/'yi kaldırır."""
    p = p.split("?", 1)[0]
    p = re.sub(r"\$\{[^}]*\}", "*", p)       # JS template ${...}
    p = re.sub(r"\{[^}]*\}", "*", p)          # Spring {id} / {name:.+}
    p = re.sub(r"\*+", "*", p)
    p = re.sub(r"/+", "/", p)
    if len(p) > 1:
        p = p.rstrip("/")
    return p


def strip_base(p: str) -> str:
    """`${API_BASE_URL}/api/x` veya `https://host/api/x` -> `/api/x`."""
    p = re.sub(r"^https?://[^/]+", "", p)
    p = re.sub(r"^\$\{[^}]*\}", "", p)
    return p


def path_match(a: str, b: str) -> bool:
    sa, sb = a.split("/"), b.split("/")
    if len(sa) != len(sb):
        return False
    return all(x == y or x == "*" or y == "*" for x, y in zip(sa, sb))


# ---------------------------------------------------------------- backend
def scan_backend(java_root: Path):
    endpoints = []        # (method, path, file:line)
    msg_mappings = []     # (dest, file:line)
    broadcasts = []       # (dest, file:line)
    ann = re.compile(r"@(Get|Post|Put|Delete|Patch|Request)Mapping\s*(\((?P<args>[^)]*)\))?")
    for f in sorted(java_root.rglob("*.java")):
        text = f.read_text(encoding="utf-8", errors="replace")
        rel = f.relative_to(java_root.parents[3]) if len(java_root.parents) > 3 else f
        lines = text.splitlines()
        class_prefix = ""
        class_seen = False
        for i, line in enumerate(lines, 1):
            stripped = line.strip()
            if stripped.startswith("//") or stripped.startswith("*"):
                continue
            if re.search(r"\b(class|interface)\s+\w+", line) and not class_seen:
                class_seen = True
            m = ann.search(line)
            if m:
                kind = m.group(1)
                args = m.group("args") or ""
                paths = re.findall(r'"([^"]*)"', args) or [""]
                method = kind.upper()
                if kind == "Request":
                    mm = re.search(r"RequestMethod\.(\w+)", args)
                    method = mm.group(1) if mm else "ANY"
                if kind == "Request" and not class_seen:
                    class_prefix = paths[0]
                    continue
                for p in paths:
                    endpoints.append((method, norm_path("/" + class_prefix.strip("/") + "/" + p.strip("/")), f"{rel}:{i}"))
            for mm in re.finditer(r'@MessageMapping\s*\(\s*"([^"]+)"', line):
                d = mm.group(1)
                msg_mappings.append((norm_path("/app/" + d.lstrip("/")), f"{rel}:{i}"))
            for mm in re.finditer(r'convertAndSendToUser\s*\([^,]+,\s*"([^"]+)"', line):
                broadcasts.append((norm_path("/user/" + mm.group(1).lstrip("/")), f"{rel}:{i}"))
            for mm in re.finditer(r'convertAndSend\s*\(\s*"([^"]+)"\s*(\+)?', line):
                d = mm.group(1) + ("*" if mm.group(2) else "")
                broadcasts.append((norm_path(d), f"{rel}:{i}"))
            # Değişkene atanmış hedefler: String destination = "/topic/..." + id
            for mm in re.finditer(r'"(/(?:topic|queue)/[^"]*)"\s*(\+)?', line):
                if "convertAndSend" in line:
                    continue
                d = mm.group(1) + ("*" if mm.group(2) else "")
                if d.startswith("/queue/"):   # dispatcher.sendPrivateMessage(user, "/queue/x") -> /user/queue/x
                    d = "/user" + d
                broadcasts.append((norm_path(d), f"{rel}:{i}"))
    return endpoints, msg_mappings, broadcasts


# ---------------------------------------------------------------- frontend
def scan_frontend(src_root: Path):
    calls = []      # (method|None, path, file:line)
    sends = []      # (dest, file:line)
    subs = []       # (dest, file:line)
    http_call = re.compile(r"\b\w+\.(" + "|".join(HTTP_METHODS) + r")\s*\(\s*" + STRING_LIT, re.S)
    fetch_call = re.compile(r"\bfetch\s*\(\s*" + STRING_LIT, re.S)
    send_call = re.compile(r"\.(send|publish)\s*\(\s*(?:\{\s*destination\s*:\s*)?" + STRING_LIT, re.S)
    dest_prop = re.compile(r"destination\s*:\s*" + STRING_LIT)
    sub_call = re.compile(r"\.subscribe\s*\(\s*" + STRING_LIT, re.S)
    any_lit = re.compile(STRING_LIT)

    for f in sorted(src_root.rglob("*.js*")):
        if "node_modules" in f.parts or f.suffix not in (".js", ".jsx"):
            continue
        text = f.read_text(encoding="utf-8", errors="replace")
        rel = f.relative_to(src_root.parent)

        def loc(pos):
            return f"{rel}:{text.count(chr(10), 0, pos) + 1}"

        for m in http_call.finditer(text):
            p = strip_base(m.group("s"))
            if p.startswith("/"):
                calls.append((m.group(1).upper(), norm_path(p), loc(m.start())))
        for m in fetch_call.finditer(text):
            p = strip_base(m.group("s"))
            if p.startswith("/"):
                calls.append((None, norm_path(p), loc(m.start())))
        for rx in (send_call, dest_prop):
            for m in rx.finditer(text):
                d = m.group("s")
                if d.startswith("/app/"):
                    sends.append((norm_path(d), loc(m.start())))
        for m in sub_call.finditer(text):
            d = m.group("s")
            if d.startswith(STOMP_PREFIXES):
                subs.append((norm_stomp_sub(d), loc(m.start())))
        # subscribe(değişken) durumları için: STOMP hedefi gibi görünen tüm literal'ler
        for m in any_lit.finditer(text):
            d = m.group("s")
            if d.startswith(("/topic/", "/user/queue/", "/queue/")) or re.match(r"^/user/\$\{[^}]+\}/queue/", d):
                subs.append((norm_stomp_sub(d), loc(m.start())))
    # tekrarları kaldır
    sends = sorted(set(sends))
    subs = sorted(set(subs))
    return calls, sends, subs


def norm_stomp_sub(d: str) -> str:
    d = re.sub(r"^/user/\$\{[^}]+\}/", "/user/", d)   # /user/${username}/queue/x -> /user/queue/x
    d = norm_path(d)
    if d.startswith("/queue/"):
        d = "/user" + d
    return d


# ---------------------------------------------------------------- main
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".", help="repo kökü")
    ap.add_argument("--list", action="store_true", help="tüm endpoint/çağrıları listele")
    a = ap.parse_args()
    root = Path(a.root).resolve()
    java_root = root / "backend/src/main/java"
    src_root = root / "frontend/src"
    if not java_root.is_dir() or not src_root.is_dir():
        sys.exit(f"backend/src/main/java veya frontend/src bulunamadı (root={root})")

    endpoints, msg_mappings, broadcasts = scan_backend(java_root)
    calls, sends, subs = scan_frontend(src_root)
    problems = 0

    def ep_matches(method, path):
        return [e for e in endpoints
                if path_match(e[1], path) and (method is None or e[0] in (method, "ANY"))]

    print("== REST: backend karşılığı olmayan frontend çağrıları ==")
    seen = set()
    for method, path, where in calls:
        if path in ("", "/") or path == "*":
            continue
        if not ep_matches(method, path):
            key = (method, path)
            other = [e for e in endpoints if path_match(e[1], path)]
            hint = f"  (path var ama method farklı: {', '.join(sorted({e[0] for e in other}))})" if other else ""
            print(f"  ✗ {method or '?':6} {path:55} {where}{hint}")
            if key not in seen:
                problems += 1
                seen.add(key)
    if not seen:
        print("  ✓ yok")

    print("\n== REST: frontend'de çağrılmayan backend endpoint'leri (bilgi) ==")
    unused = [e for e in endpoints
              if not any(path_match(e[1], c[1]) and (c[0] is None or e[0] in (c[0], "ANY")) for c in calls)]
    for method, path, where in unused:
        print(f"  · {method:6} {path:55} {where}")
    if not unused:
        print("  ✓ yok")

    print("\n== STOMP: @MessageMapping karşılığı olmayan /app gönderimleri ==")
    bad = [s for s in sends if not any(path_match(m[0], s[0]) for m in msg_mappings)]
    for d, where in bad:
        print(f"  ✗ {d:55} {where}")
    problems += len({d for d, _ in bad})
    if not bad:
        print("  ✓ yok")

    print("\n== STOMP: backend'in hiç yayın yapmadığı abonelik hedefleri ==")
    bad = [s for s in subs if not any(path_match(b[0], s[0]) for b in broadcasts)]
    for d, where in bad:
        print(f"  ✗ {d:55} {where}")
    problems += len({d for d, _ in bad})
    if not bad:
        print("  ✓ yok")

    if a.list:
        print("\n== Tüm backend REST endpoint'leri ==")
        for e in endpoints:
            print(f"  {e[0]:6} {e[1]:55} {e[2]}")
        print("\n== @MessageMapping ==")
        for m in msg_mappings:
            print(f"  {m[0]:55} {m[1]}")
        print("\n== Backend yayın hedefleri ==")
        for b in sorted(set(broadcasts)):
            print(f"  {b[0]:55} {b[1]}")

    print(f"\nToplam uyuşmazlık: {problems}")
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
