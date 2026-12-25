"""Fetch only exact public artifacts matching the supplied SHA-512 hashes."""
import hashlib
import json
from pathlib import Path
from urllib.request import Request, urlopen

HASHES = {
    "cobblemon.jar": "060579fb8ac67ddd131c9cc9076ef512cda9e66e7a584c7c82326be9ef0cbb69ce6c99ff772aa78f990dc1b771bac02f3bbba68a9c7ff68c557009c64f733d04",
    "cobbreeding.jar": "1c986d7d7ce331bd9a1d4a3f4b1da6cee8e420e294189c4ad876a38884f4229b2a3dd8b3a4a72e9873fa50ac1980f60255d78936e15c0bb833d3177a431b749c",
    # Compile only, for the optional hooks into their buttons.
    "sophisticatedcore.jar": "37a3dc0851b7bbf8aa2567965f682f05eeb6856d9408b8615ba1a483f93079f50a7c7f62b8034cfa090df303202ed28f425eb56e607b41484aef7b81195c1803",
    "toms_storage.jar": "53db61b4486616b3a78dfff83b58f9424dd9bf525ea3db4e444ff0403fb70aa9ab7fc097dff2f49665e480bce936b32be76b3051a5aff217898b2b94d846d30b",
}
def fetch(url):
    with urlopen(Request(url, headers={"User-Agent": "Nimm-Egg-Manager/0.1 (GitHub CI)"}), timeout=120) as response:
        return response.read()
Path("libs").mkdir(exist_ok=True)
for name, digest in HASHES.items():
    version = json.loads(fetch(f"https://api.modrinth.com/v2/version_file/{digest}?algorithm=sha512"))
    entry = next(f for f in version["files"] if f["hashes"]["sha512"] == digest)
    data = fetch(entry["url"])
    if hashlib.sha512(data).hexdigest() != digest:
        raise RuntimeError(f"Hash mismatch: {name}")
    Path("libs", name).write_bytes(data)
    print(f"Verified {name}")
