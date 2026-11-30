"""Validate exact build receipts and raw SlimeGlue release archives."""
import hashlib
import json
import os
from pathlib import Path
import re
import sys
import zipfile


def receipt(run, artifacts, repo, source, run_id, name):
    if (run.get("id") != int(run_id) or run.get("path") != ".github/workflows/gradle.yml"
            or run.get("event") != "push" or run.get("head_branch") != "master"
            or run.get("head_sha") != source or run.get("status") != "completed"
            or run.get("conclusion") != "success"
            or (run.get("head_repository") or {}).get("full_name") != repo):
        raise ValueError("Build is not the successful exact-source master workflow")
    matches = [a for a in artifacts["artifacts"] if a.get("name") == name]
    if len(matches) != 1:
        raise ValueError("Missing or ambiguous raw release artifact")
    a = matches[0]
    if (a.get("expired") is not False or (a.get("workflow_run") or {}).get("head_sha") != source
            or not re.fullmatch(r"sha256:[a-f0-9]{64}", a.get("digest") or "")
            or type(a.get("size_in_bytes")) is not int or a["size_in_bytes"] <= 0
            or type(a.get("id")) is not int or a["id"] <= 0):
        raise ValueError("Invalid raw artifact identity")
    return a["id"], a["digest"][7:], a["size_in_bytes"]


def verify_jar(path, digest, size, version):
    data = path.read_bytes()
    if len(data) != int(size) or hashlib.sha256(data).hexdigest() != digest:
        raise ValueError("Raw artifact bytes do not match build receipt")
    with zipfile.ZipFile(path) as jar:
        if jar.testzip() is not None or len(set(jar.namelist())) != len(jar.namelist()):
            raise ValueError("Corrupt or ambiguous archive")
        descriptor = jar.read("plugin.yml").decode("utf-8")
        if not re.search(r"(?m)^name: SlimeGlue\s*$", descriptor):
            raise ValueError("Wrong plugin")
        versions = re.findall(r"(?m)^version:\s*['\"]?([^'\"\s]+)", descriptor)
        if versions != [version]:
            raise ValueError("Wrong version")
        main = "com/xzavier0722/mc/plugin/slimeglue/SlimeGlue.class"
        classes = [n for n in jar.namelist() if n.endswith(".class")]
        if main not in classes:
            raise ValueError("Missing plugin main class")
        for name in classes:
            header = jar.read(name)[:8]
            if len(header) != 8 or header[:4] != bytes.fromhex("cafebabe") or not 45 <= int.from_bytes(header[6:8], "big") <= 65:
                raise ValueError("Invalid or unsupported class: " + name)


if __name__ == "__main__":
    if sys.argv[1] == "receipt":
        a, d, s = receipt(json.loads(Path(sys.argv[2]).read_text()), json.loads(Path(sys.argv[3]).read_text()),
                          os.environ["GITHUB_REPOSITORY"], os.environ["EXPECTED_SOURCE"], os.environ["BUILD_RUN_ID"], os.environ["OUTPUT_NAME"])
        print(f"artifact_id={a}\ndigest={d}\nsize={s}")
    elif sys.argv[1] == "jar":
        verify_jar(Path(sys.argv[2]), *sys.argv[3:])
    else:
        raise SystemExit("Unknown validation mode")
