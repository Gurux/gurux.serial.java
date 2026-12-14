"""Validate JNI architectures and create a versioned GitHub release bundle."""
from hashlib import sha256
from pathlib import Path
import re
import struct
import sys
from zipfile import ZipFile, ZipInfo

root = Path(__file__).resolve().parent
resources = root / "target/native-resources"
out = root / "target/native-release"


def validate(folder, data):
    if folder.startswith("win"):
        pe = struct.unpack_from("<I", data, 60)[0]
        machine = 0x14C if folder == "win32" else 0x8664
        valid = data[:2] == b"MZ" and data[pe:pe+6] == b"PE\0\0" + struct.pack("<H", machine)
    elif folder == "macOS":
        magic, count = struct.unpack_from(">II", data)
        valid = magic == 0xCAFEBABE and count == 2 and {
            struct.unpack_from(">I", data, 8 + i * 20)[0] for i in range(2)
        } == {0x01000007, 0x0100000C}
    else:
        bits, machine = {"linux86Amd": (1, 3), "linux64Amd": (2, 62),
                         "linux32Arm": (1, 40), "linux64Arm": (2, 183),
                         "aarch64": (2, 183)}[folder]
        valid = (data[:6] == b"\x7fELF" + bytes([bits, 1])
                 and struct.unpack_from("<HH", data, 16) == (3, machine))
    if not valid or b"Java_gurux_io_NativeCode_getPortNames" not in data:
        raise ValueError(f"Invalid JNI library for {folder}")


def package(version):
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version):
        raise ValueError("Expected a numeric major.minor.patch version")
    libraries = {}
    for folder in ("win32", "win64", "linux86Amd", "linux64Amd", "linux32Arm",
                   "linux64Arm", "aarch64", "macOS"):
        filename = ("gurux.serial.java.dll" if folder.startswith("win") else
                    "libgurux.serial.java.dylib" if folder == "macOS" else "libgurux.serial.java.so")
        name = f"{folder}/{filename}"
        data = (resources / name).read_bytes()
        validate(folder, data)
        libraries[name] = data
    if libraries["linux64Arm/libgurux.serial.java.so"] != libraries["aarch64/libgurux.serial.java.so"]:
        raise ValueError("ARM64 aliases differ")
    out.mkdir(parents=True, exist_ok=True)
    archive = out / f"gurux.serial.native-{version}.zip"
    with ZipFile(archive, "w") as bundle:
        for name, data in libraries.items():
            entry = ZipInfo(name)
            entry.create_system = 3
            entry.external_attr = 0o100644 << 16
            bundle.writestr(entry, data)
    digest = sha256(archive.read_bytes()).hexdigest()
    (out / (archive.name + ".sha256")).write_text(f"{digest}  {archive.name}\n", encoding="ascii")
    lock = f"native.version={version}\nnative.sha256={digest}\n"
    (out / "native.properties").write_text(lock, encoding="ascii")
    print(lock)


if __name__ == "__main__":
    package(sys.argv[1])
