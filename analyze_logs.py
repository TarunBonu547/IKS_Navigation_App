#!/usr/bin/env python3
"""Summarize IKS field-test CSV logs using pandas."""

import argparse
import math
from pathlib import Path

import pandas as pd


# These are the current headers defined by MainActivity's CSV writer.
HEADERS = {
    "heading_test.csv": [
        "timestamp", "trial_id", "route_id", "true_bearing", "raw_az",
        "fixed185_az", "calibrated_az", "sun_az", "sun_alt", "offset",
        "lock_ok", "lat", "lon", "selected_method",
    ],
    "distance_test.csv": [
        "timestamp", "trial_id", "route_id", "steps", "true_distance_m",
        "end_error_m", "stride_m", "est_distance_m",
    ],
    "clock_test.csv": [
        "timestamp", "clock_error_min", "offset_deg", "sun_az", "sun_alt",
    ],
    "setup_test.csv": [
        "timestamp", "device_model", "android_version", "app_version",
        "placement", "site", "notes",
    ],
}

HEADING_METHODS = [
    ("raw", "raw_az"),
    ("fixed185", "fixed185_az"),
    ("calibrated", "calibrated_az"),
]


def read_logs(folder):
    logs = {}
    for filename, expected_header in HEADERS.items():
        path = folder / filename
        if not path.is_file():
            raise FileNotFoundError(f"Required CSV is missing: {path}")
        frame = pd.read_csv(path)
        if list(frame.columns) != expected_header:
            raise ValueError(
                f"Unexpected header in {path.name}: {list(frame.columns)!r}; "
                f"expected the header written by MainActivity: {expected_header!r}"
            )
        logs[filename] = frame
    return logs


def wrap180(values):
    return (values + 180.0) % 360.0 - 180.0


def number(value):
    return "-" if pd.isna(value) else f"{value:.2f}"


def heading_table(frame):
    locked = pd.to_numeric(frame["lock_ok"], errors="coerce").eq(1)
    excluded_from_calibrated = int((~locked).sum())
    rows = []
    for method, column in HEADING_METHODS:
        eligible = frame.loc[locked] if column == "calibrated_az" else frame
        corrected = pd.to_numeric(eligible[column], errors="coerce")
        truth = pd.to_numeric(eligible["true_bearing"], errors="coerce")
        signed = wrap180(corrected - truth).dropna()
        absolute = signed.abs()
        rows.append(
            "| {method} | {n} | {mean_signed} | {sd_signed} | {max_signed} "
            "| {mean_abs} | {sd_abs} | {max_abs} |".format(
                method=method,
                n=len(signed),
                mean_signed=number(signed.mean()),
                sd_signed=number(signed.std()),
                max_signed=number(signed.max()),
                mean_abs=number(absolute.mean()),
                sd_abs=number(absolute.std()),
                max_abs=number(absolute.max()),
            )
        )
    return [
        "## Table IV - Heading error (degrees)",
        "",
        f"Rows with `lock_ok=0` remain in raw/fixed185; {excluded_from_calibrated} "
        "non-locked row(s) are excluded from calibrated. Each method uses its own "
        "CSV column; `selected_method` does not choose the error series. Signed "
        "error is wrapped to [-180, 180).",
        "",
        "| Method | n | Mean signed | SD signed | Max signed | Mean absolute | SD absolute | Max absolute |",
        "|---|---:|---:|---:|---:|---:|---:|---:|",
        *rows,
        "",
    ]


def distance_table(frame):
    frame = frame.copy()
    frame["true_distance_m"] = pd.to_numeric(frame["true_distance_m"], errors="coerce")
    frame["est_distance_m"] = pd.to_numeric(frame["est_distance_m"], errors="coerce")
    frame["end_error_m"] = pd.to_numeric(frame["end_error_m"], errors="coerce")
    eligible = frame[
        frame["true_distance_m"].gt(0)
        & frame["est_distance_m"].notna()
        & frame["route_id"].notna()
    ].copy()
    eligible["percent_error"] = (
        (eligible["est_distance_m"] - eligible["true_distance_m"])
        / eligible["true_distance_m"]
        * 100.0
    )
    rows = []
    for route_id, group in eligible.groupby("route_id", sort=True):
        error = group["percent_error"]
        rows.append(
            "| {route} | {n} | {mean} | {sd} | {end_error} |".format(
                route=route_id,
                n=len(error),
                mean=number(error.mean()),
                sd=number(error.std()),
                end_error=number(group["end_error_m"].mean()),
            )
        )
    return [
        "## Table V - Distance error by route",
        "",
        "Percent error = `(est_distance_m - true_distance_m) / true_distance_m x 100`; "
        "`est_distance_m` is the app's estimate from saved calibrated stride.",
        "",
        "| route_id | n | Mean percent error | SD percent error | Mean end_error_m |",
        "|---|---:|---:|---:|---:|",
        *(rows or ["| - | 0 | - | - | - |"]),
        "",
    ]


def circular_mean_degrees(values):
    radians = values.map(math.radians)
    sin_mean = radians.map(math.sin).mean()
    cos_mean = radians.map(math.cos).mean()
    return (math.degrees(math.atan2(sin_mean, cos_mean)) + 180.0) % 360.0 - 180.0


def clock_table(frame):
    frame = frame.copy()
    frame["clock_error_min"] = pd.to_numeric(frame["clock_error_min"], errors="coerce")
    frame["offset_deg"] = pd.to_numeric(frame["offset_deg"], errors="coerce")
    valid = frame.dropna(subset=["clock_error_min", "offset_deg"])
    baseline_values = valid.loc[valid["clock_error_min"].eq(0), "offset_deg"]
    baseline = circular_mean_degrees(baseline_values) if not baseline_values.empty else None
    rows = []
    for error_minutes, group in valid.groupby("clock_error_min", sort=True):
        mean_offset = circular_mean_degrees(group["offset_deg"])
        if baseline is None:
            mean_change = None
        else:
            changes = wrap180(group["offset_deg"] - baseline)
            mean_change = changes.mean()
        rows.append(
            "| {error} | {n} | {offset} | {change} |".format(
                error=number(error_minutes),
                n=len(group),
                offset=number(mean_offset),
                change=number(mean_change),
            )
        )
    baseline_note = (
        "Offset change is wrapped relative to the circular mean of the 0-minute "
        "clock-error rows."
        if baseline is not None
        else "Offset change is unavailable because there are no 0-minute baseline rows."
    )
    return [
        "## Clock test - Offset change versus clock error",
        "",
        baseline_note,
        "",
        "| clock_error_min | n | Mean offset_deg | Mean offset change from 0 min (deg) |",
        "|---:|---:|---:|---:|",
        *(rows or ["| - | 0 | - | - |"]),
        "",
    ]


def build_report(logs, input_folder):
    label = (
        "**FAKE synthetic validation data - NOT collected on a device.**"
        if "FAKE" in input_folder.name
        else f"Input folder: `{input_folder}`."
    )
    return "\n".join(
        [
            "# IKS field-test log analysis",
            "",
            label,
            "",
            *heading_table(logs["heading_test.csv"]),
            *distance_table(logs["distance_test.csv"]),
            *clock_table(logs["clock_test.csv"]),
        ]
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("folder", type=Path, help="folder containing the four app CSVs")
    args = parser.parse_args()
    folder = args.folder.expanduser().resolve()
    report = build_report(read_logs(folder), folder)
    output = Path.cwd() / "analysis_out" / "tables.md"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(report, encoding="utf-8")
    print(report)
    print(f"\nSaved analysis to {output}")


if __name__ == "__main__":
    main()
