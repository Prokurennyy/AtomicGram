#!/usr/bin/env python3
"""Signs the update file that installed clients read, see own_update.h.
usage: make_update.py KEY OUT VERSION CHANGELOG FILE...
KEY is a file with the private key: base64 of an Ed25519 key in PKCS#8 DER, one line."""
import base64, datetime, hashlib, json, pathlib, subprocess, sys, tempfile

key, out, version, changelog, *files = sys.argv[1:]
data = json.dumps({
    'product': 'AtomicGram Windows',
    'version': version,
    'published': datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'),
    'changelog': changelog,
    'files': [{'name': pathlib.Path(f).name, 'sha256': hashlib.sha256(pathlib.Path(f).read_bytes()).hexdigest()} for f in files],
}, ensure_ascii=False, indent=1).encode()
with tempfile.TemporaryDirectory() as tmp:
    der, text = pathlib.Path(tmp, 'key'), pathlib.Path(tmp, 'data')
    der.touch(0o600)
    der.write_bytes(base64.b64decode(''.join(pathlib.Path(key).read_text().split()), validate=True))
    text.write_bytes(data)
    run = lambda *a: subprocess.run(['openssl', *a], check=True, capture_output=True).stdout
    signature = run('pkeyutl', '-sign', '-rawin', '-keyform', 'DER', '-inkey', str(der), '-in', str(text))
    public = run('pkey', '-inform', 'DER', '-in', str(der), '-pubout', '-outform', 'DER')[-32:].hex()
pathlib.Path(out).write_bytes(base64.b64encode(signature) + b'\n' + data)
print(public)
