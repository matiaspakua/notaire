#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/gates/check_changelog_unreleased.py"""
import runpy
from pathlib import Path

TARGET = Path(__file__).resolve().parents[2] / "framework" / "ai-sdlc" / "gates" / "check_changelog_unreleased.py"
runpy.run_path(str(TARGET), run_name="__main__")
