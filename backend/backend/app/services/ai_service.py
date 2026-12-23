import base64
from concurrent.futures import ThreadPoolExecutor
import json
import logging
import re
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

from app.core.config import settings
from app.schemas import GenerateContentRequest

logger = logging.getLogger(__name__)


class GeminiAPIError(Exception):
    """Kept under the existing name to avoid breaking router imports."""
    def __init__(self, message: str, status_code: int | None = None):
        super().__init__(message)
        self.status_code = status_code


def _clean(value) -> str:
    if value is None:
        return ""
    return str(value).strip()


def _slug(value: str) -> str:
    value = re.sub(r"[^a-zA-Z0-9]+", "", value.lower())
    return value[:24] or "business"


def _build_image_prompt(request: GenerateContentRequest) -> str:
    business = request.business_profile
    colors = ", ".join(business.brand_colors or []) or "professional, balanced colors"
    business_name = _clean(business.business_name) or "local business"
    sector = _clean(business.sector)
    sub_sector = _clean(business.sub_sector)
    description = _clean(business.description)
    audience = _clean(business.target_audience)
    personality = _clean(business.brand_personality)
    occasion = _clean(request.occasion)
    post_type = _clean(request.post_type) or "social media promotional post"
    goal = _clean(request.goal) or "brand awareness"

    details = [
        f"Create a premium visual for {business_name}, a business in {sector} {sub_sector}.",
        f"Business description: {description}." if description else "",
        f"Target audience: {audience}." if audience else "",
        f"Brand personality: {personality}." if personality else "",
        f"Campaign occasion: {occasion}." if occasion else "",
        f"Post format: {post_type}. Campaign goal: {goal}.",
        f"Use this brand colour palette: {colors}.",
        "Create a polished, visually striking social media advertisement.",
        "Use professional lighting, strong composition, realistic details and premium commercial photography.",
        "Keep the main subject clear and visually prominent.",
        "Do not generate text, letters, captions, watermarks, logos or typography.",
        "Square 1:1 composition, suitable for Instagram and Facebook.",
    ]
    return " ".join(part for part in details if part)


def _build_caption(request: GenerateContentRequest) -> str:
    business = request.business_profile
    name = _clean(business.business_name) or "Our Business"
    description = _clean(business.description)
    sector = _clean(business.sub_sector) or _clean(business.sector) or "our services"
    occasion = _clean(request.occasion)
    audience = _clean(business.target_audience)
    tone = (_clean(request.tone) or _clean(business.tone_of_voice) or "professional").lower()

    opening = (
        f"Celebrate {occasion} with {name}! This season is the perfect moment to explore something special."
        if occasion
        else f"Discover what makes {name} stand out today!"
    )
    if description:
        middle = description.rstrip(".") + f". Built with care for {audience or 'our community'}."
    else:
        middle = f"We take pride in delivering trusted {sector} tailored for {audience or 'every customer'}."

    if "friendly" in tone or "casual" in tone:
        ending = "Drop by or send us a message anytime—we would love to welcome you and share more!"
    elif "luxury" in tone or "premium" in tone:
        ending = "Experience refined quality, thoughtful craftsmanship, and attention to every detail with us."
    else:
        ending = "Reach out to our team today to learn more and see how we can help you."

    return f"{opening}\n\n{middle}\n\n{ending}"


def _build_hashtags(request: GenerateContentRequest) -> list[str]:
    business = request.business_profile
    candidates = [
        f"#{_slug(_clean(business.business_name))}",
        f"#{_slug(_clean(business.sector))}",
        f"#{_slug(_clean(business.sub_sector))}",
        "#SmallBusiness",
        "#ShopLocal",
        "#IndiaBusiness",
        "#SupportLocal",
        "#BrandAwareness",
    ]

    result = []
    for tag in candidates:
        if tag.lower() not in [item.lower() for item in result]:
            result.append(tag)
        if len(result) == 7:
            break
    return result


def _call_gemini_text(request: GenerateContentRequest, api_key: str | None = None) -> dict | None:
    """
    Generates caption, hashtags, CTA, and reel idea via Google Gemini generateContent API.
    Falls back to gemini-2.5-flash if the configured model returns 404, and returns None on failure.
    """
    effective_key = _clean(api_key) or _clean(settings.api_key)
    if not effective_key:
        return None

    business = request.business_profile
    name = _clean(business.business_name) or "Our Business"
    sector = _clean(business.sector)
    sub_sector = _clean(business.sub_sector)
    description = _clean(business.description)
    tone = _clean(request.tone) or _clean(business.tone_of_voice) or "professional"
    audience = _clean(business.target_audience) or "general customers"
    occasion = _clean(request.occasion) or "brand promotion"
    post_type = _clean(request.post_type) or "Promotional"
    goal = _clean(request.goal) or "engagement"
    preferred_cta = _clean(business.preferred_cta) or "Get in touch with us today!"

    prompt = (
        "You are an expert social media copywriter for small businesses. "
        "Return ONLY valid JSON with keys: "
        '"caption" (string, 4-6 engaging sentences separated into 2-3 short paragraphs with a strong hook, story/value, and natural emojis), '
        '"hashtags" (array of 5-7 relevant hashtag strings starting with #), '
        '"cta" (string, compelling call to action), '
        '"reel_idea" (string or null). '
        f"Business: {name} ({sector} {sub_sector}). Description: {description}. "
        f"Target audience: {audience}. Tone: {tone}. Post type: {post_type}. "
        f"Occasion: {occasion}. Goal: {goal}. Preferred CTA style: {preferred_cta}. "
        f"Include hashtags: {request.include_hashtags}. Include CTA: {request.include_cta}. "
        f"Include reel idea: {request.include_reel_idea}."
    )

    configured_model = _clean(settings.gemini_model) or "gemini-2.5-flash"
    models_to_try = [configured_model]
    if configured_model != "gemini-2.5-flash":
        models_to_try.append("gemini-2.5-flash")

    payload = {
        "contents": [{"parts": [{"text": prompt}]}],
        "generationConfig": {
            "responseMimeType": "application/json",
            "temperature": 0.7,
        },
    }

    for model_name in models_to_try:
        url = f"https://generativelanguage.googleapis.com/v1beta/models/{model_name}:generateContent"
        req = Request(
            url,
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "Content-Type": "application/json",
                "x-goog-api-key": effective_key,
            },
            method="POST",
        )
        try:
            with urlopen(req, timeout=15) as resp:
                raw = json.loads(resp.read().decode("utf-8"))
            text = raw["candidates"][0]["content"]["parts"][0]["text"].strip()
            if text.startswith("```"):
                text = re.sub(r"^```(?:json)?\s*|\s*```$", "", text, flags=re.DOTALL).strip()
            parsed = json.loads(text)
            if isinstance(parsed, dict) and _clean(parsed.get("caption")):
                return parsed
        except HTTPError as exc:
            err_body = exc.read().decode("utf-8", errors="replace")[:300]
            logger.warning("Gemini (%s) returned HTTP %s: %s", model_name, exc.code, err_body)
            if exc.code == 404 and model_name != models_to_try[-1]:
                continue
            return None
        except Exception as exc:
            logger.warning("Gemini text generation failed: %s", exc)
            return None

    return None


def _call_cloudflare_image(prompt: str) -> str:
    """
    Generates an image via Cloudflare Workers AI (10,000 free neurons/day) and returns a base64 data URI.
    """
    account_id = _clean(settings.cloudflare_account_id)
    api_token = _clean(settings.cloudflare_api_token)
    if not account_id or not api_token:
        raise RuntimeError("CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_API_TOKEN must be configured in environment variables.")

    model = _clean(settings.cloudflare_image_model) or "@cf/black-forest-labs/flux-1-schnell"
    url = f"https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/run/{model}"
    req = Request(
        url,
        data=json.dumps({"prompt": prompt, "steps": 4}).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_token}",
        },
        method="POST",
    )
    try:
        with urlopen(req, timeout=90) as response:
            raw_bytes = response.read()
            content_type = response.headers.get("Content-Type", "").split(";")[0].lower()

        if content_type.startswith("image/"):
            encoded = base64.b64encode(raw_bytes).decode("ascii")
            return f"data:{content_type};base64,{encoded}"

        parsed = json.loads(raw_bytes.decode("utf-8"))
        b64_img = parsed.get("result", {}).get("image")
        if not b64_img:
            raise RuntimeError("Cloudflare Workers AI returned no image.")
        return f"data:image/png;base64,{b64_img}"
    except HTTPError as exc:
        error_body = exc.read().decode("utf-8", errors="replace")[:400]
        logger.error("Cloudflare Workers AI returned HTTP %s: %s", exc.code, error_body)
        raise RuntimeError(f"Cloudflare Workers AI failed (HTTP {exc.code}): {error_body}") from exc
    except (URLError, TimeoutError) as exc:
        logger.exception("Could not connect to Cloudflare Workers AI")
        raise RuntimeError("Could not reach Cloudflare Workers AI.") from exc


def generate_post_content(
    request: GenerateContentRequest,
    api_key: str | None = None
) -> dict:
    """
    Generates post copy via Google Gemini (with template fallback) and generates
    the image via Cloudflare Workers AI in parallel for faster response times.
    """
    business = request.business_profile
    image_prompt = _build_image_prompt(request) if request.include_image_prompt else ""

    if request.include_image_prompt:
        logger.info("Running Gemini text + Cloudflare image generation in parallel")
        with ThreadPoolExecutor(max_workers=2) as executor:
            text_future = executor.submit(_call_gemini_text, request, api_key)
            image_future = executor.submit(_call_cloudflare_image, image_prompt)
            gemini_text = text_future.result()
            generated_image = image_future.result()
    else:
        gemini_text = _call_gemini_text(request, api_key=api_key)
        generated_image = None

    if gemini_text:
        caption = _clean(gemini_text.get("caption"))
        raw_tags = gemini_text.get("hashtags") or []
        hashtags = (
            [t if str(t).startswith("#") else f"#{t}" for t in raw_tags if _clean(t)][:7]
            if request.include_hashtags
            else []
        )
        cta = _clean(gemini_text.get("cta")) if request.include_cta else ""
        reel_idea = _clean(gemini_text.get("reel_idea")) or None if request.include_reel_idea else None
    else:
        caption = _build_caption(request)
        hashtags = _build_hashtags(request) if request.include_hashtags else []
        cta = (
            _clean(business.preferred_cta) or "Get in touch with us today!"
            if request.include_cta
            else ""
        )
        reel_idea = None
        if request.include_reel_idea:
            name = _clean(business.business_name) or "the business"
            reel_idea = (
                f"Create a short behind-the-scenes video showcasing {name}, "
                "its products or services, and the experience it offers."
            )

    model_used = f"Gemini ({_clean(settings.gemini_model) or 'gemini-2.5-flash'})" if gemini_text else "Template"

    if request.include_image_prompt:
        model_used = f"Cloudflare ({_clean(settings.cloudflare_image_model) or 'flux-1-schnell'})"

    return {
        "caption": caption,
        "hashtags": hashtags,
        "cta": cta,
        "image_prompt": image_prompt,
        "generated_image": generated_image,
        "reel_idea": reel_idea,
        "business_id": business.id,
        "model_used": model_used,
    }
