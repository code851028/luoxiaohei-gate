#!/usr/bin/env python3
"""语法门禁：在没有 Minecraft 类路径的情况下找出真正的语法错误。

用法： python3 scripts/check_syntax.py [--javac PATH]

原理
----
`javac -proc:none` 在没有 MC/Forge 类路径时，会先把所有源文件**解析**一遍，
因此括号、引号、分号一类的问题一定会暴露出来；随后的大量
"cannot find symbol / package does not exist" 属于预期噪音。

注意两个坑（都踩过）：
1. 中文 Windows 上 javac 输出本地化消息（"错误:"），任何按 "error:" 匹配的
   检查都会静默失效 —— 这里强制 `-J-Duser.language=en`。
2. javac 会把长消息按终端宽度折行，折行后的续行没有 "error:" 前缀，
   逐行匹配会漏掉消息尾部 —— 这里先把续行拼回上一条诊断再分类。
"""

from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
SRC = REPO / "src" / "main" / "java"

# 缺少 MC 类路径时必然出现的错误（预期噪音）。
BENIGN = (
    "cannot find symbol",
    "does not exist",
    "symbol:",
    "location:",
    "cannot be applied",
    "incompatible types",
    "does not override",
    "no suitable method",
    "no suitable constructor",
    "cannot access",
    "static import only",
    "unmappable character",
    "is not abstract",
    "cannot infer",
    "bad operand types",
    "inconvertible types",
    "unreported exception",
    "might not have been initialized",
    "method does not override",
    "abstract method",
    "is not abstract and does not override",
    "constructor is already defined",
    "no interface expected here",  # 由缺失的 import 引发
    "cannot be dereferenced",
    "array required, but",
    "void cannot be dereferenced",
    "cannot assign a value to final variable",
    "package does not exist",
    "cannot inherit from final",
    "unexpected type",
    "required:",
    "found:",
    "reason:",
    # 缺少类路径时，形参里含有无法解析的类型，重载决议会误报歧义。
    "is ambiguous",
    "reference to",
)

DIAG = re.compile(r"^(?P<path>\S*\.java):(?P<line>\d+): (?P<kind>error|warning): (?P<msg>.*)$")


def find_javac(explicit: str | None) -> str:
    if explicit:
        return explicit
    home = os.environ.get("JAVA_HOME")
    if home:
        for name in ("javac.exe", "javac"):
            candidate = Path(home) / "bin" / name
            if candidate.exists():
                return str(candidate)
    return "javac"


def merged_diagnostics(raw: str) -> list[str]:
    """把被折行的诊断拼回一条，只保留 error 消息正文。"""
    diags: list[str] = []
    for line in raw.splitlines():
        stripped = line.rstrip()
        match = DIAG.match(stripped)
        if match:
            if match.group("kind") == "error":
                diags.append(f"{match.group('path')}:{match.group('line')}: {match.group('msg')}")
            else:
                diags.append("")  # 占位，避免 warning 的续行粘到上一条 error
            continue
        if stripped.lstrip().startswith("^") or not stripped.strip():
            continue
        if diags and diags[-1]:
            diags[-1] += " " + stripped.strip()
    return [d for d in diags if d]


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    parser = argparse.ArgumentParser()
    parser.add_argument("--javac", default=None)
    parser.add_argument("--include-tests", action="store_true")
    args = parser.parse_args()

    javac = find_javac(args.javac)
    files = sorted(str(p) for p in SRC.rglob("*.java"))
    if not files:
        print(f"no java sources under {SRC}", file=sys.stderr)
        return 2

    with tempfile.TemporaryDirectory() as out:
        cmd = [
            javac,
            "-J-Duser.language=en",
            "-J-Duser.country=US",
            "-encoding",
            "UTF-8",
            "-proc:none",
            "-nowarn",
            "-Xmaxerrs",
            "100000",
            "-d",
            out,
            *files,
        ]
        proc = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace")

    diags = merged_diagnostics(proc.stdout + proc.stderr)
    fatal = [d for d in diags if not any(k in d.lower() for k in BENIGN)]

    print(f"javac: {javac}")
    print(f"sources: {len(files)}")
    print(f"diagnostics: {len(diags)} (expected noise: {len(diags) - len(fatal)})")

    if fatal:
        print(f"\n{len(fatal)} fatal syntax error(s):\n")
        for line in fatal[:80]:
            print(line)
        return 1

    print("syntax ok")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
