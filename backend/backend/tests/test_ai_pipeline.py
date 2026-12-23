import json
import unittest
from unittest.mock import patch

from app.core.config import settings
from app.schemas import GenerateContentRequest, GenerationBusinessProfile
from app.services.ai_service import generate_post_content


class _FakeResponse:
    def __init__(self, body: bytes, content_type: str = "application/json"):
        self._body = body
        self.headers = {"Content-Type": content_type}

    def read(self) -> bytes:
        return self._body

    def __enter__(self):
        return self

    def __exit__(self, exc_type, exc, tb):
        return False


class AIPipelineTests(unittest.TestCase):
    def setUp(self):
        profile = GenerationBusinessProfile(
            id="business-1",
            business_name="Nexora Studio",
            sector="Tech",
            description="AI marketing tools",
        )
        self.request = GenerateContentRequest(
            business_profile=profile,
            occasion="Product Launch",
            include_image_prompt=True,
            include_hashtags=True,
            include_cta=True,
            include_reel_idea=True,
        )

    def test_gemini_caption_and_cloudflare_image(self):
        gemini_json = {
            "caption": "Elevate your brand today with Nexora Studio!",
            "hashtags": ["NexoraStudio", "#Tech"],
            "cta": "Book a demo!",
            "reel_idea": "Quick 15s product tour.",
        }
        gemini_response = {
            "candidates": [{"content": {"parts": [{"text": json.dumps(gemini_json)}]}}]
        }
        with (
            patch.object(settings, "api_key", "AIza_test_key"),
            patch.object(settings, "gemini_model", "gemini-2.5-flash"),
            patch.object(settings, "cloudflare_account_id", "cf-acc-123"),
            patch.object(settings, "cloudflare_api_token", "cf-tok-123"),
            patch(
                "app.services.ai_service.urlopen",
                side_effect=[
                    _FakeResponse(json.dumps(gemini_response).encode("utf-8"), "application/json"),
                    _FakeResponse(json.dumps({"result": {"image": "aW1n"}}).encode("utf-8"), "application/json"),
                ],
            ),
        ):
            result = generate_post_content(self.request)

        self.assertEqual(result["caption"], gemini_json["caption"])
        self.assertEqual(result["hashtags"], ["#NexoraStudio", "#Tech"])
        self.assertEqual(result["cta"], "Book a demo!")
        self.assertEqual(result["reel_idea"], "Quick 15s product tour.")
        self.assertEqual(result["generated_image"], "data:image/png;base64,aW1n")
        self.assertIn("Cloudflare", result["model_used"])

    def test_gemini_failure_falls_back_to_template_with_cloudflare_image(self):
        with (
            patch.object(settings, "api_key", "AIza_test_key"),
            patch.object(settings, "cloudflare_account_id", "cf-acc-123"),
            patch.object(settings, "cloudflare_api_token", "cf-tok-123"),
            patch(
                "app.services.ai_service.urlopen",
                side_effect=[
                    TimeoutError("gemini timeout"),
                    TimeoutError("cf text timeout"),
                    _FakeResponse(json.dumps({"result": {"image": "aW1n"}}).encode("utf-8"), "application/json"),
                ],
            ),
        ):
            result = generate_post_content(self.request)

        self.assertIn("Nexora Studio", result["caption"])
        self.assertTrue(len(result["hashtags"]) > 0)
        self.assertEqual(result["generated_image"], "data:image/png;base64,aW1n")

    def test_missing_cloudflare_credentials_raises_runtime_error(self):
        with (
            patch.object(settings, "api_key", ""),
            patch.object(settings, "cloudflare_account_id", ""),
            patch.object(settings, "cloudflare_api_token", ""),
        ):
            with self.assertRaises(RuntimeError) as ctx:
                generate_post_content(self.request)

        self.assertIn("CLOUDFLARE_ACCOUNT_ID", str(ctx.exception))
