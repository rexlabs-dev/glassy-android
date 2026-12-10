#!/usr/bin/env bash
# Privacy gate for source code: rejects logging, printing and networking APIs,
# and signing files committed to the repository.
set -euo pipefail
cd "$(dirname "$0")/.."

status=0
PATTERN='android\.util\.Log|\bLog\.[vdiwe]\(|\bTimber\b|\bprintln\(|printStackTrace|java\.net\.|javax\.net\.|\bokhttp|\bretrofit|\bWebView\b'
if grep -rnE "$PATTERN" app/src/main core/src/main; then
    echo "FAIL: logging or networking API found in app code"
    status=1
fi

if git ls-files | grep -iE '\.(jks|keystore|p12|pfx|pem)$'; then
    echo "FAIL: signing or key file is tracked by git"
    status=1
fi

[ "$status" -eq 0 ] && echo "PASS: source privacy checks"
exit "$status"
