#!/usr/bin/env python3
import json, sys
from pathlib import Path
root = Path(__file__).resolve().parents[1]
gate = json.loads((root / "docs/release-gate.json").read_text())
version = sys.argv[1] if len(sys.argv) > 1 else "v1.0.0"
if version == "v1.0.0" and not gate["stable_ready"]:
    print("Stable release BLOCKED:")
    print("\n".join(gate["blockers"]))
    sys.exit(1)
print("Version gate accepted:", version)
