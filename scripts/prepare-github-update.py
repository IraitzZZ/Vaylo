#!/usr/bin/env python3
"""Stage the APK and update index for the GitHub download channel."""

import hashlib
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

PACKAGE = "com.vaylo.app.drivepreview"
CERTIFICATE = "fa170b819533023be344ac1fd429ae515c07a904a2fa5a1b1b3904a8d3d806ef"
DOWNLOADS = Path(__file__).resolve().parents[1] / "downloads"


def prepare(apk: Path, build_tools: Path) -> None:
    certificates = subprocess.check_output(
        [build_tools / "apksigner", "verify", "--print-certs", apk], text=True
    )
    signers = re.findall(r"^Signer #[0-9]+ certificate SHA-256 digest: ([a-f0-9]+)$",
                         certificates, re.MULTILINE)
    if signers != [CERTIFICATE]:
        sys.exit("El APK debe usar el mismo certificado que Vaylo Conducción.")

    manifest = subprocess.check_output([build_tools / "aapt", "dump", "badging", apk], text=True)
    package = re.search(
        r"^package: name='([^']+)' versionCode='([0-9]+)' versionName='([0-9]{1,6}\.[0-9]{1,6}\.[0-9]{1,6})-conduccion'",
        manifest, re.MULTILINE,
    )
    if not package or package[1] != PACKAGE:
        sys.exit("El APK debe compilarse con :app:assembleGithub.")
    version, code = package[3], int(package[2])
    with apk.open("rb") as source:
        digest = hashlib.file_digest(source, "sha256").hexdigest()
    feed = DOWNLOADS / "update.json"
    if feed.exists():
        previous = json.loads(feed.read_text())
        if code <= previous["versionCode"] and digest != previous["sha256"]:
            sys.exit("Incrementa versionCode antes de preparar otra actualización.")

    destination = DOWNLOADS / f"Vaylo-Conduccion-{version}.apk"
    if apk.resolve() != destination:
        shutil.copyfile(apk, destination)
    feed.write_text(json.dumps({
        "packageName": PACKAGE,
        "version": version,
        "versionCode": code,
        "sha256": digest,
        "bytes": destination.stat().st_size,
    }, indent=2) + "\n")
    print(destination)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit("Uso: prepare-github-update.py APK DIRECTORIO_BUILD_TOOLS")
    prepare(Path(sys.argv[1]), Path(sys.argv[2]))
