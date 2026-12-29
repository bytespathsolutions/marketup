import base64
import json
import logging
import re
import uuid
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
    colors = ", ".join(business.brand_colors or []) or "warm gold, deep navy, and crisp white"
    business_name = _clean(business.business_name) or "modern brand"
    sector = _clean(business.sector) or "lifestyle"
    sub_sector = _clean(business.sub_sector)
    description = _clean(business.description)
    occasion = _clean(request.occasion)
    post_type = _clean(request.post_type) or "Promotional"

    if occasion and description:
        core_scene = f"{occasion}, featuring {description} for {business_name}"
    elif occasion:
        core_scene = f"{occasion} for {business_name} ({sector} {sub_sector})".strip()
    elif description:
        core_scene = f"{description} for {business_name}"
    else:
        core_scene = f"a sleek {sector} {sub_sector} showcase for {business_name}".strip()

    return (
        f"High-craft {post_type.lower()} visual of {core_scene}. "
        f"Use exact color palette: {colors}. "
        "Strong focal subject, natural proportions, balanced lighting, crisp sharp details, "
        "square 1:1 social media composition."
    )


def _build_caption(request: GenerateContentRequest) -> str:
    business = request.business_profile
    name = _clean(business.business_name) or "Our Business"
    description = _clean(business.description)
    sector = _clean(business.sub_sector) or _clean(business.sector) or "our services"
    occasion = _clean(request.occasion)
    audience = _clean(business.target_audience) or "our community"
    tone = (_clean(request.tone) or _clean(business.tone_of_voice) or "professional").lower()

    opening = (
        f"✨ Celebrating {occasion} with {name}! Here is to new beginnings, fresh ideas, and unforgettable moments ahead."
        if occasion
        else f"✨ Discover what makes {name} stand out! We are here to bring fresh energy and real value to your day."
    )
    if description:
        body = (
            f"{description.rstrip('.')}. Every detail we craft is designed with {audience} in mind, "
            f"blending quality, reliability, and care into everything we deliver."
        )
    else:
        body = (
            f"At {name}, we take pride in delivering standout {sector} tailored specifically for {audience}. "
            "Whether you are exploring something new or returning as a regular, we are focused on making every experience effortless."
        )

    if "friendly" in tone or "casual" in tone:
        closing = (
            "What are you most excited about right now? Drop a comment below or send us a DM—we would love to hear from you and help you get started!"
        )
    elif "luxury" in tone or "premium" in tone:
        closing = (
            "Experience refined quality, thoughtful craftsmanship, and attention to every detail. "
            "Connect with our team today to explore our latest offerings."
        )
    else:
        closing = (
            "Ready to take the next step? Reach out to our team today, share this post with someone who needs it, and let us build something great together!"
        )

    return f"{opening}\n\n{body}\n\n{closing}"


def _build_hashtags(request: GenerateContentRequest) -> list[str]:
    business = request.business_profile
    candidates = [
        f"#{_slug(_clean(business.business_name))}",
        f"#{_slug(_clean(business.sector))}",
        f"#{_slug(_clean(business.sub_sector))}",
        "#SmallBusiness",
        "#ShopLocal",
        "#BrandGrowth",
        "#SupportLocal",
        "#DigitalMarketing",
    ]

    result = []
    for tag in candidates:
        if tag.lower() not in [item.lower() for item in result]:
            result.append(tag)
        if len(result) == 7:
            break
    return result


def _build_copy_prompt(request: GenerateContentRequest) -> str:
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
    colors = ", ".join(business.brand_colors or []) or "modern brand colors"

    return (
        "You are an expert social media strategist and art director for small businesses. "
        "Return ONLY valid JSON with these exact keys:\n"
        '- "caption": A rich, high-converting social media caption of 5 to 8 sentences formatted into 3 short paragraphs '
        "(strong scroll-stopping hook with 1-2 relevant emojis, engaging story/value proposition tailored to the business and occasion, and an interactive closing question).\n"
        '- "hashtags": Array of 6 to 8 targeted hashtag strings starting with #.\n'
        '- "cta": A compelling 1-sentence call to action.\n'
        '- "reel_idea": A creative short-form video/reel concept (or null if Include reel idea is False).\n'
        '- "image_style": Must be exactly "photorealistic" or "commercial_graphic". '
        'Use "photorealistic" for real-world photography, people, hands, food, interiors, events, or natural scenes. '
        'Use "commercial_graphic" for product mockups, promotional flyers, posters, sale/offer graphics, stylized illustrations, or branded ad layouts.\n'
        '- "image_prompt": A crisp, concrete visual scene description (40-80 words) for an AI image generator. '
        "CRITICAL RULES FOR image_prompt: "
        "1) Preserve ALL user-specified subjects, objects, actions, quantities, colors, setting, and constraints from Occasion / Topic, Description, and Brand Colors verbatim—do NOT replace specific user requests with generic studio scenes or unrelated props. "
        "2) Specify exact composition, lighting, materials, and square 1:1 framing. "
        "3) Avoid random/garbled text unless the user explicitly asked for a poster, flyer, sign, or specific words.\n\n"
        f"Business Name: {name}\n"
        f"Industry: {sector} {sub_sector}\n"
        f"Description: {description or 'Not provided'}\n"
        f"Target Audience: {audience}\n"
        f"Brand Colors: {colors}\n"
        f"Tone: {tone}\n"
        f"Post Format: {post_type}\n"
        f"Occasion / Topic: {occasion}\n"
        f"Goal: {goal}\n"
        f"Preferred CTA Style: {preferred_cta}\n"
        f"Include hashtags: {request.include_hashtags}\n"
        f"Include CTA: {request.include_cta}\n"
        f"Include reel idea: {request.include_reel_idea}"
    )


def _parse_json_content(raw_text: str) -> dict | None:
    text = raw_text.strip()
    if text.startswith("```"):
        text = re.sub(r"^```(?:json)?\s*|\s*```$", "", text, flags=re.DOTALL).strip()
    try:
        parsed = json.loads(text)
    except Exception:
        match = re.search(r"\{.*\}", text, flags=re.DOTALL)
        if not match:
            return None
        try:
            parsed = json.loads(match.group(0))
        except Exception:
            return None
    if not isinstance(parsed, dict) or not _clean(parsed.get("caption")):
        return None
    return parsed


def _call_gemini_text(request: GenerateContentRequest, api_key: str | None = None) -> dict | None:
    """
    Generates rich caption, hashtags, CTA, reel idea, and art-directed image prompt via Google Gemini.
    """
    effective_key = _clean(api_key) or _clean(settings.api_key)
    if not effective_key:
        return None

    prompt = _build_copy_prompt(request)
    configured_model = _clean(settings.gemini_model) or "gemini-2.5-flash"
    models_to_try = [configured_model]
    if configured_model != "gemini-2.5-flash":
        models_to_try.append("gemini-2.5-flash")

    payload = {
        "contents": [{"parts": [{"text": prompt}]}],
        "generationConfig": {
            "responseMimeType": "application/json",
            "temperature": 0.8,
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
            text = raw["candidates"][0]["content"]["parts"][0]["text"]
            parsed = _parse_json_content(text)
            if parsed:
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


def _call_cloudflare_text(request: GenerateContentRequest) -> dict | None:
    """
    Generates rich caption, hashtags, CTA, reel idea, and art-directed image prompt via Cloudflare Workers AI LLM.
    Used when Gemini is unavailable or fails.
    """
    account_id = _clean(settings.cloudflare_account_id)
    api_token = _clean(settings.cloudflare_api_token)
    if not account_id or not api_token:
        return None

    model = _clean(settings.cloudflare_text_model) or "@cf/meta/llama-3.3-70b-instruct-fp8-fast"
    url = f"https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/run/{model}"
    payload = {
        "messages": [
            {"role": "system", "content": "You output only valid JSON objects."},
            {"role": "user", "content": _build_copy_prompt(request)},
        ],
        "max_tokens": 700,
        "temperature": 0.75,
    }
    req = Request(
        url,
        data=json.dumps(payload).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_token}",
        },
        method="POST",
    )
    try:
        with urlopen(req, timeout=25) as resp:
            raw = json.loads(resp.read().decode("utf-8"))
        text = raw.get("result", {}).get("response", "")
        return _parse_json_content(text)
    except Exception as exc:
        logger.warning("Cloudflare text generation failed: %s", exc)
        return None


_COMMERCIAL_GRAPHIC_KEYWORDS = (
    "poster",
    "flyer",
    "banner",
    "graphic",
    "illustration",
    "vector",
    "3d render",
    "mockup",
    "product shot",
    "product showcase",
    "sale",
    "discount",
    "offer",
    "infographic",
    "logo",
    "typography",
    "ad layout",
    "promotional",
    "announcement",
    "brochure",
    "card",
)

_PHOTOREALISTIC_KEYWORDS = (
    "photo",
    "photography",
    "photorealistic",
    "portrait",
    "person",
    "people",
    "hand",
    "hands",
    "candid",
    "lifestyle",
    "real-world",
    "interior",
    "outdoor",
    "street",
    "kitchen",
    "cafe",
    "restaurant",
    "food",
    "behind the scenes",
)


def _select_cloudflare_image_model(
    request: GenerateContentRequest,
    prompt: str,
    ai_text: dict | None = None,
) -> str:
    """
    Selects the most suitable Cloudflare Workers AI image model for the prompt:
    - @cf/leonardo/lucid-origin for commercial ads, product mockups, posters, and graphic scenes
    - @cf/black-forest-labs/flux-2-dev for photorealism, people/hands, objects, and strict scene adherence
    """
    realism_model = (
        _clean(settings.cloudflare_image_model_realism)
        or _clean(settings.cloudflare_image_model)
        or "@cf/black-forest-labs/flux-2-dev"
    )
    commercial_model = (
        _clean(settings.cloudflare_image_model_commercial)
        or "@cf/leonardo/lucid-origin"
    )

    if ai_text:
        style = _clean(ai_text.get("image_style")).lower()
        if style in ("commercial_graphic", "commercial", "graphic", "graphic_ad", "ad"):
            return commercial_model
        if style in ("photorealistic", "realism", "photo"):
            return realism_model

    combined = " ".join([
        _clean(request.occasion),
        _clean(request.post_type),
        _clean(request.goal),
        prompt,
    ]).lower()

    commercial_score = sum(1 for kw in _COMMERCIAL_GRAPHIC_KEYWORDS if kw in combined)
    realism_score = sum(1 for kw in _PHOTOREALISTIC_KEYWORDS if kw in combined)

    if commercial_score > realism_score and commercial_score > 0:
        return commercial_model
    return realism_model


def _encode_multipart_form(fields: dict[str, str]) -> tuple[bytes, str]:
    """Encodes simple text fields as multipart/form-data for models like flux-2-dev."""
    boundary = f"----MarketUpBoundary{uuid.uuid4().hex}"
    chunks: list[bytes] = []
    for name, value in fields.items():
        chunks.append(f"--{boundary}\r\n".encode("utf-8"))
        chunks.append(f'Content-Disposition: form-data; name="{name}"\r\n\r\n'.encode("utf-8"))
        chunks.append(f"{value}\r\n".encode("utf-8"))
    chunks.append(f"--{boundary}--\r\n".encode("utf-8"))
    return b"".join(chunks), f"multipart/form-data; boundary={boundary}"


def _call_cloudflare_image(prompt: str, model: str | None = None) -> str:
    """
    Generates an image via Cloudflare Workers AI (10,000 free neurons/day) and returns a base64 data URI.
    Supports both multipart/form-data models (flux-2-dev) and JSON models (lucid-origin).
    """
    account_id = _clean(settings.cloudflare_account_id)
    api_token = _clean(settings.cloudflare_api_token)
    if not account_id or not api_token:
        raise RuntimeError("CLOUDFLARE_ACCOUNT_ID and CLOUDFLARE_API_TOKEN must be configured in environment variables.")

    selected_model = (
        _clean(model)
        or _clean(settings.cloudflare_image_model_realism)
        or _clean(settings.cloudflare_image_model)
        or "@cf/black-forest-labs/flux-2-dev"
    )
    url = f"https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/run/{selected_model}"

    if "flux-2-dev" in selected_model:
        body, content_type_header = _encode_multipart_form({
            "prompt": prompt,
            "width": "1024",
            "height": "1024",
            "steps": "25",
        })
    elif "lucid-origin" in selected_model:
        body = json.dumps({
            "prompt": prompt,
            "width": 1024,
            "height": 1024,
            "guidance": 6.0,
            "steps": 28,
        }).encode("utf-8")
        content_type_header = "application/json"
    else:
        body = json.dumps({
            "prompt": prompt,
            "steps": 8,
        }).encode("utf-8")
        content_type_header = "application/json"

    req = Request(
        url,
        data=body,
        headers={
            "Content-Type": content_type_header,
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
    Generates rich post copy and an art-directed image prompt via Gemini (with Cloudflare LLM
    and local template fallbacks), then generates the image via Cloudflare Workers AI.
    """
    business = request.business_profile
    gemini_text = _call_gemini_text(request, api_key=api_key)
    cf_text = None if gemini_text else _call_cloudflare_text(request)
    ai_text = gemini_text or cf_text

    if ai_text:
        caption = _clean(ai_text.get("caption"))
        raw_tags = ai_text.get("hashtags") or []
        hashtags = (
            [t if str(t).startswith("#") else f"#{t}" for t in raw_tags if _clean(t)][:8]
            if request.include_hashtags
            else []
        )
        cta = _clean(ai_text.get("cta")) if request.include_cta else ""
        reel_idea = _clean(ai_text.get("reel_idea")) or None if request.include_reel_idea else None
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

    image_prompt = ""
    generated_image = None
    if gemini_text:
        model_used = f"Gemini ({_clean(settings.gemini_model) or 'gemini-2.5-flash'})"
    elif cf_text:
        model_used = "Cloudflare Llama 3.3"
    else:
        model_used = "Template"

    if request.include_image_prompt:
        llm_img_prompt = _clean(ai_text.get("image_prompt")) if ai_text else ""
        image_prompt = llm_img_prompt or _build_image_prompt(request)
        selected_image_model = _select_cloudflare_image_model(request, image_prompt, ai_text=ai_text)
        logger.info("Sending image generation request to Cloudflare Workers AI (%s)", selected_image_model)
        generated_image = _call_cloudflare_image(image_prompt, model=selected_image_model)
        model_used = f"Cloudflare ({selected_image_model})"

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
