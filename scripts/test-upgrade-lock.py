#!/usr/bin/env python3
"""Regression: process-mode service start must not inherit the upgrade lock FD.

upgrade.sh holds an flock(2) lock on FD 9 while upgrading.  The Java service
started from service_start_process used to inherit FD 9, so the upgrade lock
stayed held for the lifetime of the service and every later upgrade failed
with "已有升级在执行".
"""

import fcntl
import os
import pathlib
import signal
import subprocess
import tempfile
import time


ROOT = pathlib.Path(__file__).resolve().parents[1]


def try_exclusive_lock(path: pathlib.Path) -> bool:
    fd = os.open(path, os.O_CREAT | os.O_RDWR, 0o600)
    try:
        fcntl.flock(fd, fcntl.LOCK_EX | fcntl.LOCK_NB)
        return True
    except BlockingIOError:
        return False
    finally:
        os.close(fd)


def main() -> None:
    with tempfile.TemporaryDirectory(prefix="mp-upgrade-lock.") as tmp:
        prefix = pathlib.Path(tmp)
        for directory in ("conf", "run", "logs", "current/scripts"):
            (prefix / directory).mkdir(parents=True, exist_ok=True)
        (prefix / "conf/micro-platform.env").write_text(
            "SERVER_PORT=18999\nJAVA_BIN=/usr/bin/true\n", encoding="utf-8"
        )
        run_jar = prefix / "current/scripts/run-jar.sh"
        run_jar.write_text("#!/usr/bin/env bash\nexec sleep 60\n", encoding="utf-8")
        run_jar.chmod(0o755)

        lock = prefix / "run/upgrade.lock"
        held_fd = os.open(lock, os.O_CREAT | os.O_RDWR, 0o600)
        fcntl.flock(held_fd, fcntl.LOCK_EX | fcntl.LOCK_NB)
        os.dup2(held_fd, 9)
        os.set_inheritable(9, True)
        child_pid = None
        try:
            env = os.environ.copy()
            env.update({"PREFIX": str(prefix), "START_MODE": "process"})
            script = (
                "set -euo pipefail\n"
                ". scripts/lib/common.sh\n"
                ". scripts/lib/service.sh\n"
                'START_MODE=process PREFIX="$PREFIX" service_start_process\n'
            )
            result = subprocess.run(
                ["bash", "-c", script],
                cwd=ROOT,
                env=env,
                pass_fds=(9,),
                check=False,
            )
            if result.returncode != 0:
                raise SystemExit("service_start_process failed")
            child_pid = int((prefix / "run/micro-platform.pid").read_text())

            # The parent upgrade shell must keep its own lock while the child
            # runs; only the inherited child copy may be closed.
            if try_exclusive_lock(lock):
                raise AssertionError("service start dropped the parent's lock")

            os.close(9)
            os.close(held_fd)
            held_fd = -1
            if not try_exclusive_lock(lock):
                raise AssertionError(
                    "service child inherited FD 9; upgrade lock is still held"
                )
            print("PASS: process-mode service does not inherit upgrade lock FD")
        finally:
            if held_fd != -1:
                os.close(held_fd)
            try:
                os.close(9)
            except OSError:
                pass
            if child_pid:
                try:
                    os.kill(child_pid, signal.SIGTERM)
                except ProcessLookupError:
                    pass
                for _ in range(30):
                    try:
                        os.kill(child_pid, 0)
                    except ProcessLookupError:
                        break
                    time.sleep(0.1)


if __name__ == "__main__":
    main()
