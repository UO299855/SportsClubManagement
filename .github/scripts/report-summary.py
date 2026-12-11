#!/usr/bin/env python3
"""Prints the JaCoCo coverage summary and the PIT mutation summary as text tables.

Usage:
    report-summary.py coverage [target/site/jacoco-ut/jacoco.csv]
    report-summary.py mutation [target/pit-reports/mutations.csv]

The output is plain Markdown, so it can be shown in the build console and appended to $GITHUB_STEP_SUMMARY.
"""
import csv
import sys
from collections import OrderedDict

COUNTERS = [("INSTRUCTION", "Instructions"), ("BRANCH", "Branches"), ("LINE", "Lines"), ("METHOD", "Methods")]


def pct(part, total):
    return "n/a" if total == 0 else f"{100.0 * part / total:.2f}%"


def table(headers, rows):
    out = ["| " + " | ".join(headers) + " |", "|" + "|".join("---" for _ in headers) + "|"]
    out += ["| " + " | ".join(str(c) for c in r) + " |" for r in rows]
    return "\n".join(out)


def coverage(path):
    with open(path, encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    totals = []
    for key, label in COUNTERS:
        covered = sum(int(r[key + "_COVERED"]) for r in rows)
        total = covered + sum(int(r[key + "_MISSED"]) for r in rows)
        totals.append((label, covered, total, pct(covered, total)))
    print("## JaCoCo coverage\n")
    print(table(["Counter", "Covered", "Total", "Coverage"], totals))

    packages = OrderedDict()
    for r in rows:
        packages.setdefault(".".join(r["PACKAGE"].split(".")[:3]), []).append(r)
    detail = []
    for package, items in sorted(packages.items()):
        cells = [package]
        for key in ("INSTRUCTION", "BRANCH", "LINE"):
            covered = sum(int(r[key + "_COVERED"]) for r in items)
            total = covered + sum(int(r[key + "_MISSED"]) for r in items)
            cells.append(pct(covered, total))
        detail.append(cells)
    print("\n### By package (first three levels)\n")
    print(table(["Package", "Instructions", "Branches", "Lines"], detail))


def mutation(path):
    with open(path, encoding="utf-8") as f:
        rows = list(csv.reader(f))
    # mutations.csv has no header: file, class, mutator, method, line, status, killing test
    counts = OrderedDict((s, 0) for s in ("KILLED", "SURVIVED", "NO_COVERAGE", "TIMED_OUT", "MEMORY_ERROR",
                                          "RUN_ERROR", "NON_VIABLE"))
    for r in rows:
        counts[r[5]] = counts.get(r[5], 0) + 1
    total = sum(counts.values())
    detected = counts["KILLED"] + counts["TIMED_OUT"] + counts["MEMORY_ERROR"]
    covered_total = total - counts["NO_COVERAGE"]
    print("## PIT mutation testing\n")
    print(table(["Status", "Mutants"], [(k, v) for k, v in counts.items() if v] + [("**Total**", total)]))
    print(f"\nMutation score: {pct(detected, total)} ({detected}/{total}); "
          f"test strength: {pct(detected, covered_total)} ({detected}/{covered_total})")


if __name__ == "__main__":
    mode = sys.argv[1] if len(sys.argv) > 1 else "coverage"
    if mode == "coverage":
        coverage(sys.argv[2] if len(sys.argv) > 2 else "target/site/jacoco-ut/jacoco.csv")
    elif mode == "mutation":
        mutation(sys.argv[2] if len(sys.argv) > 2 else "target/pit-reports/mutations.csv")
    else:
        sys.exit(__doc__)
