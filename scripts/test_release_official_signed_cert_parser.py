#!/usr/bin/env python3
"""Unit tests for the apksigner certificate parser embedded in .github/workflows/release-official-signed.yml."""

import contextlib
import io
import os
import re
import tempfile
import textwrap
import unittest

OFFICIAL_SHA1_HEX = "70c7a926cde863f1f26a84b8f66303c9c9f9bb9d"
OFFICIAL_SHA1_COLON = "70:C7:A9:26:CD:E8:63:F1:F2:6A:84:B8:F6:63:03:C9:C9:F9:BB:9D"
WRONG_SHA1_HEX = "1111111111111111111111111111111111111111"

WORKFLOW_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    ".github",
    "workflows",
    "release-official-signed.yml",
)

BADGING_OK = "\n".join(
    [
        "package: name='in.evorez.executing' versionCode='19' versionName='1.0.0.3'",
        "sdkVersion:'26'",
        "targetSdkVersion:'35'",
    ]
)


def extract_cert_parser_code() -> str:
    with open(WORKFLOW_PATH, encoding="utf-8") as fh:
        txt = fh.read()
    m = re.search(
        r"ACTUAL_SHA1_NORM=\$\(python3 - <<'PY'\n(.*?)\n\s*PY\b",
        txt,
        flags=re.DOTALL,
    )
    if not m:
        raise RuntimeError("Could not locate certificate parser block in release-official-signed.yml")
    return textwrap.dedent(m.group(1))


PARSER_CODE = compile(extract_cert_parser_code(), WORKFLOW_PATH, "exec")


def run_workflow_cert_parser(verify_text: str, badging_text: str = BADGING_OK) -> str:
    with tempfile.TemporaryDirectory() as tmpdir:
        with open(os.path.join(tmpdir, "apksigner_signed_verify.txt"), "w", encoding="utf-8") as fh:
            fh.write(verify_text)
        with open(os.path.join(tmpdir, "signed_badging.txt"), "w", encoding="utf-8") as fh:
            fh.write(badging_text)

        old_env = os.environ.copy()
        try:
            os.environ["RUNNER_TEMP"] = tmpdir
            os.environ["EXPECTED_VC"] = "19"
            os.environ["EXPECTED_VN"] = "1.0.0.3"
            os.environ["EXPECTED_CERT_SHA1"] = OFFICIAL_SHA1_COLON
            stdout_buf = io.StringIO()
            with contextlib.redirect_stdout(stdout_buf):
                exec(PARSER_CODE, {})
            return stdout_buf.getvalue().strip()
        finally:
            os.environ.clear()
            os.environ.update(old_env)


class ReleaseOfficialSignedCertParserTests(unittest.TestCase):
    def test_signer_hash1_format_passes_and_normalizes(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v1 scheme (JAR signing): true",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                "Signer #1 certificate DN: CN=EVOREZ",
                f"Signer #1 certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
            ]
        )
        self.assertEqual(run_workflow_cert_parser(out), OFFICIAL_SHA1_COLON)

    def test_v3_0_signer_format_only_passes(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v1 scheme (JAR signing): true",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                "  V3.0 Signer: certificate DN: CN=EVOREZ",
                f"  V3.0 Signer: certificate SHA-1 digest: {OFFICIAL_SHA1_COLON}",
            ]
        )
        self.assertEqual(run_workflow_cert_parser(out), OFFICIAL_SHA1_COLON)

    def test_both_signer_hash1_and_v3_0_signer_matching_passes(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v1 scheme (JAR signing): true",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"Signer #1 certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
                f"V3.0 Signer: certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
            ]
        )
        self.assertEqual(run_workflow_cert_parser(out), OFFICIAL_SHA1_COLON)

    def test_mismatched_signer_hash1_certificate_fails(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"Signer #1 certificate SHA-1 digest: {WRONG_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit) as ctx:
            run_workflow_cert_parser(out)
        self.assertIn("mismatch", str(ctx.exception).lower())

    def test_mismatched_v3_0_signer_certificate_fails(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"V3.0 Signer: certificate SHA-1 digest: {WRONG_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit) as ctx:
            run_workflow_cert_parser(out)
        self.assertIn("mismatch", str(ctx.exception).lower())

    def test_conflicting_signer_hash1_and_v3_0_signer_fails(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"Signer #1 certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
                f"V3.0 Signer: certificate SHA-1 digest: {WRONG_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit) as ctx:
            run_workflow_cert_parser(out)
        self.assertIn("mismatch", str(ctx.exception).lower())

    def test_multiple_signers_count_fails(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 2",
                f"Signer #1 certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
                f"Signer #2 certificate SHA-1 digest: {WRONG_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit) as ctx:
            run_workflow_cert_parser(out)
        self.assertIn("exactly 1 signer", str(ctx.exception).lower())

    def test_extra_signer_hash2_even_if_count_forged_fails(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"Signer #1 certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
                f"Signer #2 certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit) as ctx:
            run_workflow_cert_parser(out)
        self.assertIn("extra signer", str(ctx.exception).lower())

    def test_duplicate_v3_0_signer_lines_fail(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"V3.0 Signer: certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
                f"V3.0 Signer: certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit) as ctx:
            run_workflow_cert_parser(out)
        self.assertIn("multiple sha-1", str(ctx.exception).lower())

    def test_source_stamp_only_rejected(self):
        out = "\n".join(
            [
                "Verifies",
                "Verified using v2 scheme (APK Signature Scheme v2): true",
                "Verified using v3 scheme (APK Signature Scheme v3): true",
                "Number of signers: 1",
                f"Source Stamp Signer certificate SHA-1 digest: {OFFICIAL_SHA1_HEX}",
            ]
        )
        with self.assertRaises(SystemExit):
            run_workflow_cert_parser(out)


if __name__ == "__main__":
    unittest.main(verbosity=2)
