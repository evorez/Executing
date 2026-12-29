#!/usr/bin/env python3
"""Turn a local video into stills that an image-capable agent can actually read.

I cannot watch a video: there is no decoder in my loop, no audio path, and no
route from this sandbox to youtube/instagram. What I *can* do is look at frames,
so this tool exists to make that cheap and honest about its limits.

    python3 scripts/watch_video.py clip.mp4                # 8 evenly spaced frames
    python3 scripts/watch_video.py clip.mp4 --frames 16    # denser
    python3 scripts/watch_video.py clip.mp4 --at 12.5      # one moment
    python3 scripts/watch_video.py clip.mp4 --sheet        # + a single contact sheet

Frames land in tmp/frames/ (gitignored) at most 720 px wide. Prints the probe
line and the paths, nothing else - the reading happens when the paths are opened
as images.

ffmpeg comes from `pip install --break-system-packages imageio-ffmpeg`, which
bundles a static binary; no apt, no distro packages, no extra hosts beyond pypi.
"""
from __future__ import annotations

import argparse
import re
import shutil
import subprocess
import sys
from pathlib import Path

OUT = Path("tmp/frames")


def ffmpeg() -> str:
    exe = shutil.which("ffmpeg")
    if exe:
        return exe
    try:
        import imageio_ffmpeg  # noqa: PLC0415 - optional dependency, probed on use
    except ModuleNotFoundError:
        sys.exit("no ffmpeg on PATH and imageio-ffmpeg is not installed:\n"
                 "  pip install --break-system-packages imageio-ffmpeg")
    return imageio_ffmpeg.get_ffmpeg_exe()


def probe(exe: str, src: Path) -> tuple[float, str]:
    out = subprocess.run([exe, "-hide_banner", "-i", str(src)],
                         capture_output=True, text=True).stderr
    dur = re.search(r"Duration: (\d+):(\d+):(\d+\.\d+)", out)
    seconds = (int(dur.group(1)) * 3600 + int(dur.group(2)) * 60 + float(dur.group(3))) if dur else 0.0
    video = re.search(r"Stream #\d+:\d+.*?: Video: ([^,]+), (\d+x\d+)", out)
    detail = f"{video.group(1)} {video.group(2)}" if video else "unknown codec"
    audio = "audio yes" if re.search(r"Stream #\d+:\d+.*?: Audio:", out) else "audio none (I cannot hear it anyway)"
    return seconds, f"{seconds:.1f}s · {detail} · {audio}"


def grab(exe: str, src: Path, at: float, dest: Path) -> bool:
    r = subprocess.run([exe, "-hide_banner", "-loglevel", "error", "-ss", f"{at:.3f}",
                        "-i", str(src), "-frames:v", "1", "-vf", "scale='min(720,iw)':-2",
                        "-q:v", "3", "-y", str(dest)], capture_output=True, text=True)
    return r.returncode == 0 and dest.exists() and dest.stat().st_size > 0


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("video", help="local video file (not a URL - the network is closed)")
    ap.add_argument("--frames", type=int, default=8, help="how many evenly spaced stills (default 8)")
    ap.add_argument("--at", type=float, default=None, help="a single timestamp in seconds")
    ap.add_argument("--sheet", action="store_true", help="also write one contact sheet")
    a = ap.parse_args()

    src = Path(a.video)
    if str(src).startswith(("http://", "https://")):
        sys.exit("that is a URL: this sandbox has no route to youtube/instagram/etc.\n"
                 "download happens on your device, then drop the file here.")
    if not src.exists():
        sys.exit(f"not found: {src}")

    OUT.mkdir(parents=True, exist_ok=True)
    exe = ffmpeg()
    seconds, line = probe(exe, src)
    print(f"{src.name}: {line}")

    stem = re.sub(r"[^A-Za-z0-9_-]+", "-", src.stem)[:40]
    times = [a.at] if a.at is not None else [seconds * (i + 0.5) / a.frames for i in range(a.frames)]
    written = []
    for i, t in enumerate(times, 1):
        dest = OUT / f"{stem}-{i:02d}.jpg"
        if grab(exe, src, max(t, 0.0), dest):
            written.append(dest)
        else:
            print(f"  frame {i} at {t:.2f}s: nothing there")
    for p in written:
        print(f"  {p}")

    if a.sheet and written:
        sheet = OUT / f"{stem}-sheet.jpg"
        cols = min(4, len(written))
        r = subprocess.run([exe, "-hide_banner", "-loglevel", "error", "-y",
                            "-pattern_type", "glob", "-i", str(OUT / f"{stem}-*.jpg"),
                            "-filter_complex", f"scale=320:-2,tile={cols}x{max(1, (len(written) + cols - 1) // cols)}",
                            "-frames:v", "1", str(sheet)], capture_output=True, text=True)
        if r.returncode == 0:
            print(f"  {sheet}")

    print(f"\n{len(written)} still(s) ready. Audio is not transcribed - if the reel talks, type the gist.")
    return 0 if written else 1


if __name__ == "__main__":
    raise SystemExit(main())
