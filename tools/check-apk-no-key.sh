#!/usr/bin/env bash
# Fails when the built APK carries something shaped like a data key.
# The app asks the proxy Worker for football-data, so the published APK must carry no credential at all.
set -euo pipefail
apk="${1:?usage: check-apk-no-key.sh path/to/app.apk}"
python3 - "$apk" <<'PY'
import re, sys, zipfile
# Two 32-hex constants that Android itself puts in every app: a SQLite identity hash and an AndroidX value.
ALLOW = {"7d73d21f1bd82c9e5268b6dcf9fde2cb", "3071c8717539de5d5353f4c8cd59a032"}
z = zipfile.ZipFile(sys.argv[1])
bad = []
for name in z.namelist():
    if name.startswith("classes") and name.endswith(".dex"):
        for m in sorted(set(re.findall(rb'(?<![0-9a-fA-F])[0-9a-f]{32}(?![0-9a-fA-F])', z.read(name)))):
            if m.decode() not in ALLOW:
                bad.append((name, m.decode()))
if bad:
    for name, h in bad:
        print("::error::%s carries a 32-hex string %s. If it is a framework constant, add it to ALLOW in tools/check-apk-no-key.sh; otherwise this build carries a credential." % (name, h))
    sys.exit(1)
print("no credential-shaped string in the APK")
PY
