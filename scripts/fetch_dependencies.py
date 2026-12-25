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
    "create.jar": "11cc8fc049d2f67f6548c7abfada6b82a3adb5c7ca410a742de04bbca76e03862c518721b88d806f6e6d768a4d68531fdb903a85859b25d1484d550cc7bafd4b",
    "createcontraptionterminals.jar": "7ee2c06c244223e6f8a49a80ce617f88983e57e68bb3d34f80a90989279e4982aad6914f44881e078db394bae4a2f2ce94e08f31b187e941fc1978f7951ad824",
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
