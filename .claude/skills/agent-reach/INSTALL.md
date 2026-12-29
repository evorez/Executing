# Agent Reach — install notes for this repository

Upstream: [Panniantong/Agent-Reach](https://github.com/Panniantong/Agent-Reach) · MIT
(`.claude/skills/LICENSE-agent-reach.txt`) · skill text pinned at **1.6.3**.

The skill (`SKILL.md`) is the instruction layer. It is useless without the CLI, which is a separate
Python tool — **not** an app dependency. Nothing under `app/` imports it, `build.gradle.kts` does not
know about it, and it ships in no APK.

## Bootstrap the CLI

Verified working in this sandbox on 2026-12-29:

```bash
git clone --depth 1 https://github.com/Panniantong/Agent-Reach.git /tmp/agent-reach
python3 -m venv ~/.ar-venv
~/.ar-venv/bin/pip install /tmp/agent-reach
~/.ar-venv/bin/agent-reach channels        # prints the channel catalogue as JSON
```

Upstream's own preferred installer is `uv tool install
https://github.com/Panniantong/Agent-Reach/releases/latest/download/agent-reach.zip`. Use whichever
exists on the machine; the venv above is the one that was actually exercised here.

**Do not `pip install agent-reach`.** That name on PyPI belongs to a different, unrelated project;
upstream calls this out in its README. Install from the repository source or its release zip only.

The venv lives outside the repository on purpose (it is a tool, not vendored code) and is *not*
preserved between sessions — the three commands above are the whole reinstall.

## What works, and what cannot, here

| Channel | State in a headless sandbox |
|---|---|
| `github` | Works — uses the `gh` CLI or the public API |
| `youtube`, `v2ex`, `xueqiu`, `web` | Need their own hosts (`yt-dlp`, `v2ex.com`, `xueqiu.com`, Exa/Jina); blocked unless the network allows them |
| `twitter`, `reddit`, `xiaohongshu`, `bilibili`, `linkedin`, `boss`, `instagram`, `facebook` | Need a real browser and a logged-in session. There is no browser and no session here, so they fail with `NEED_LOGIN` — that is an environment limit, not a bug to fix |
| `youtube transcribe`, `xiaoyuzhou transcribe` | Needs a Groq/OpenAI key supplied by the user. Never put one in the repository |

Everything is read-only and outputs one line of JSON per call. The skill explicitly forbids posting,
commenting, liking, or logging in on the user's behalf — keep it that way.

## Privacy

Browser-backed channels reuse a dedicated browser profile and copy that site's existing login once.
That means the tool can read authenticated pages **of the machine it runs on**. Do not run it against
a profile you would not hand to the CLI, and do not paste cookies, keys or session files into this
repository. `AGENT_REACH_NO_CLOUD_HINT=1` disables the one-time "cloud version" hint if the
attribution query string in a URL is unwanted.
