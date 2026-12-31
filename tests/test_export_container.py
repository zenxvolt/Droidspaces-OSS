"""What an export does to the archive it was pointed at, with a made-up BusyBox and backend."""

import platform
import random
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

from dstest import REPO

ASSETS = REPO / "Android/app/src/main/assets"

# gzip fails when the file next to it says so, after it wrote something
BUSYBOX = """#!/bin/sh
here=$(dirname "$0")
case "$1" in
    gzip) [ ! -e "$here/gzip.fails" ] || { echo half; exit 1; }; exec "$@" ;;
    *) exec "$@" ;;
esac
"""


class ExportContainer(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.tmp = Path(tmp.name).resolve()
        self.bin = self.tmp / "bin"
        self.bin.mkdir()
        for name, text in (("busybox", BUSYBOX), ("droidspaces", "#!/bin/sh\necho NONE\n")):
            (self.bin / name).write_text(text)
            (self.bin / name).chmod(0o755)
        shared = (ASSETS / "operation.sh").read_text()
        self.assertIn("/data/local/Droidspaces", shared)
        (self.tmp / "operation.sh").write_text(shared.replace("/data/local/Droidspaces", str(self.tmp)))
        (self.tmp / "export_container.sh").write_text((ASSETS / "export_container.sh").read_text())
        self.dir = self.tmp / "Containers/web"
        self.rootfs = self.dir / "rootfs"
        (self.rootfs / "etc").mkdir(parents=True)
        (self.rootfs / "etc/hostname").write_text("web\n")
        self.archive = self.tmp / "backup.tar.gz"

    def add_zstd(self):
        """The zstd the APK ships, for the arch the tests run on."""
        arch = {"arm64": "aarch64", "amd64": "x86_64"}.get(platform.machine(), platform.machine())
        zstd = ASSETS / f"binaries/zstd-{arch}"
        if not zstd.exists():
            self.skipTest(f"the APK has no zstd for {arch}")
        shutil.copy(zstd, self.bin / "zstd")
        (self.bin / "zstd").chmod(0o755)

    def export(self, rootfs=None, *options):
        """The reason it failed for, or ""."""
        (self.dir / "container.config").write_text(f"name=web\nrootfs_path={rootfs or self.rootfs}\n")
        # Not sh: that is dash on Debian and Ubuntu, and an older one has no pipefail, which mksh has
        out = subprocess.run(
            ["bash", self.tmp / "export_container.sh", "web", self.archive, *options],
            capture_output=True, text=True, env={"PATH": f"{self.bin}:/usr/bin:/bin:/usr/sbin:/sbin"}).stdout
        reason = out.partition("[FAILED] ")[2].strip()
        self.assertEqual(reason == "", "Export complete" in out, out)
        self.assertEqual(sorted(p.name for p in self.dir.iterdir()), ["container.config", "rootfs"], out)
        return reason

    def test_it_works(self):
        self.assertEqual(self.export(), "")
        names = subprocess.run(["tar", "-tzf", self.archive], capture_output=True, text=True).stdout.split()
        self.assertEqual(names[0], "container.config")
        self.assertIn("./etc/hostname", names)

    def test_it_works_as_tar_zst(self):
        self.add_zstd()
        self.archive = self.tmp / "backup.TAR.ZST"
        self.assertEqual(self.export(None, "--format=zst"), "")
        self.assertEqual(self.archive.read_bytes()[:4], b"\x28\xb5\x2f\xfd")

        # The validator takes it, and the installer unpacks it, without the host's config
        for path in ("bin", "sbin", "usr"):
            (self.rootfs / path).mkdir()
        self.assertEqual(self.export(None, "--format=zst", "--with-env"), "")
        env = {"PATH": "/usr/bin:/bin", "BUSYBOX_PATH": self.bin / "busybox", "ZSTD_PATH": self.bin / "zstd"}
        subprocess.run(["bash", ASSETS / "validate_rootfs.sh", self.archive], check=True, env=env)
        self.assertEqual(self.unpack(), ["bin", "etc", "sbin", "usr"])

    def test_a_cut_tar_zst_does_not_install(self):
        self.add_zstd()
        self.archive = self.tmp / "backup.tar.zst"
        (self.rootfs / "etc/noise").write_bytes(random.Random(1).randbytes(1 << 20))
        self.assertEqual(self.export(None, "--format=zst"), "")
        self.archive.write_bytes(self.archive.read_bytes()[:-200_000])
        with self.assertRaises(subprocess.CalledProcessError):
            self.unpack()

    def unpack(self):
        """What install_container.sh makes of the archive, with a jail that is only a cd."""
        script = (ASSETS / "install_container.sh").read_text()
        start, end = script.index("unpack() {"), script.index("# Handed in as text")
        tree = self.tmp / "tree"
        shutil.rmtree(tree, ignore_errors=True)
        tree.mkdir()
        jail = 'jail() { cd "$1" && shift && "$@"; }\n'
        subprocess.run(
            ["bash", "-c", jail + script[start:end] + "unpack"], check=True, capture_output=True,
            env={"PATH": "/usr/bin:/bin", "BB": self.bin / "busybox", "ZSTD": self.bin / "zstd",
                 "ARCHIVE": self.archive, "TREE": tree})
        return sorted(p.name for p in tree.iterdir())

    def test_a_missing_zstd_fails_before_anything_is_written(self):
        self.archive.write_text("the backup from last month")
        self.assertIn("zstd is missing", self.export(None, "--format=zst"))
        self.assertEqual(self.archive.read_text(), "the backup from last month")

    def test_an_older_archive_stays_when_nothing_was_written(self):
        self.archive.write_text("the backup from last month")
        self.assertIn("There is no rootfs", self.export(self.tmp / "gone"))
        self.assertEqual(self.archive.read_text(), "the backup from last month")

    def test_the_empty_file_of_a_save_dialog_goes_when_nothing_was_written(self):
        self.archive.touch()
        self.assertIn("There is no rootfs", self.export(self.tmp / "gone"))
        self.assertFalse(self.archive.exists())

    def test_a_half_written_archive_is_removed(self):
        self.archive.write_text("the backup from last month")
        (self.bin / "gzip.fails").touch()
        self.assertIn("could not be finished", self.export())
        self.assertFalse(self.archive.exists())


if __name__ == "__main__":
    unittest.main()
