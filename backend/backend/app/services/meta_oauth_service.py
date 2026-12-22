import json
import hmac
import hashlib
import secrets
import logging
import urllib.parse
import urllib.request
import urllib.error
from datetime import datetime, timezone, timedelta
from typing import List, Dict, Any, Tuple
from sqlalchemy.orm import Session

from app.core.meta_config import meta_settings
from app.core.token_encryption import encrypt_token, decrypt_token
from app.meta_models import SocialAccount, OAuthNonce, utcnow

logger = logging.getLogger(__name__)


class MetaOAuthError(Exception):
    """Custom exception raised for Meta OAuth authentication or Graph API errors."""
    def __init__(self, message: str, status_code: int = 400):
        super().__init__(message)
        self.status_code = status_code


class MetaOAuthService:
    """
    Service managing Meta OAuth authorization flow, long-lived token exchange,
    and social account discovery (Instagram Professional & Facebook Pages).
    Uses database-backed persistent one-time nonce storage to prevent replay attacks across application instances.
    """

    SCOPES = [
        "instagram_basic",
        "instagram_content_publish",
        "pages_show_list",
        "pages_read_engagement",
        "pages_manage_posts",
        "business_management",
    ]

    INSTAGRAM_SCOPES = [
        "instagram_business_basic",
        "instagram_business_content_publish",
    ]

    FACEBOOK_SCOPES = [
        "pages_show_list",
        "pages_read_engagement",
        "pages_manage_posts",
        "business_management",
    ]

    def _get_signing_secret(self, platform: str = "meta") -> bytes:
        if platform == "instagram":
            secret = meta_settings.instagram_app_secret
            env_name = "INSTAGRAM_APP_SECRET"
        elif platform == "facebook":
            secret = meta_settings.effective_facebook_app_secret
            env_name = "FACEBOOK_APP_SECRET"
        else:
            secret = meta_settings.meta_app_secret or meta_settings.facebook_app_secret
            env_name = "META_APP_SECRET"

        if not secret:
            raise MetaOAuthError(
                f"{env_name} is not configured in backend environment. "
                f"A valid App Secret is required for OAuth state signing.",
                status_code=500,
            )
        return secret.encode("utf-8")

    def generate_state(self, business_id: str, user_id: str, platform: str = "meta") -> str:
        timestamp = int(utcnow().timestamp())
        nonce = secrets.token_hex(16)
        msg = f"{business_id}:{user_id}:{timestamp}:{nonce}"
        sig = hmac.new(self._get_signing_secret(platform), msg.encode("utf-8"), hashlib.sha256).hexdigest()[:16]
        payload = {"b": business_id, "u": user_id, "t": timestamp, "n": nonce, "s": sig}
        return urllib.parse.quote(json.dumps(payload))

    def parse_state(self, state: str, db: Session, platform: str = "meta") -> Tuple[str, str]:
        """
        Parses state parameter, validates HMAC signature, expiration timestamp,
        and atomically consumes the one-time OAuth nonce in the database.
        """
        try:
            unquoted = urllib.parse.unquote(state)
            data = json.loads(unquoted)
            b, u, t, n, s = data["b"], data["u"], data["t"], data["n"], data["s"]

            now = int(utcnow().timestamp())

            # Expiration check (valid for 15 minutes = 900s)
            if now - t > 900 or t > now + 60:
                raise MetaOAuthError("OAuth session expired. Please restart account authorization.", status_code=400)

            # HMAC signature verification
            msg = f"{b}:{u}:{t}:{n}"
            expected_sig = hmac.new(self._get_signing_secret(platform), msg.encode("utf-8"), hashlib.sha256).hexdigest()[:16]
            if not hmac.compare_digest(s, expected_sig):
                raise MetaOAuthError("OAuth state parameter signature verification failed.", status_code=400)

            # Clean up expired nonces in database
            now_dt = utcnow()
            db.query(OAuthNonce).filter(OAuthNonce.expires_at <= now_dt).delete(synchronize_session=False)

            # Check if nonce exists in persistent database store
            existing_nonce = db.query(OAuthNonce).filter(OAuthNonce.nonce == n).first()
            if existing_nonce:
                raise MetaOAuthError("OAuth state parameter has already been consumed (replay attack detected).", status_code=400)

            # Consume nonce in database
            expires_at = datetime.fromtimestamp(t + 900, timezone.utc)
            new_nonce = OAuthNonce(
                nonce=n,
                business_id=b,
                user_id=u,
                expires_at=expires_at,
            )
            db.add(new_nonce)
            db.commit()

            return b, u
        except MetaOAuthError:
            raise
        except Exception as e:
            raise MetaOAuthError("Invalid or corrupted OAuth state parameter.", status_code=400) from e

    def get_authorization_url(self, business_id: str, user_id: str) -> str:
        state = self.generate_state(business_id, user_id)
        params = {
            "client_id": meta_settings.meta_app_id,
            "redirect_uri": meta_settings.meta_redirect_uri,
            "state": state,
            "scope": ",".join(self.SCOPES),
            "response_type": "code",
        }
        base_url = f"https://www.facebook.com/{meta_settings.meta_api_version}/dialog/oauth"
        return f"{base_url}?{urllib.parse.urlencode(params)}"

    def _http_get(self, url: str) -> Dict[str, Any]:
        req = urllib.request.Request(url, headers={"User-Agent": "MarketUp-Backend/1.0"})
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as err:
            body = err.read().decode("utf-8")
            parsed_url = urllib.parse.urlsplit(url)
            logger.error(f"Meta Graph API HTTP error {err.code} on {parsed_url.netloc}{parsed_url.path}: {body}")
            try:
                parsed = json.loads(body)
                error_msg = parsed.get("error", {}).get("message", body)
            except Exception:
                error_msg = body
            raise MetaOAuthError(f"Meta API error ({err.code}) on {parsed_url.path}: {error_msg}", status_code=err.code) from err
        except Exception as err:
            logger.error("Meta API connection error")
            raise MetaOAuthError(f"Failed to connect to Meta Graph API: {err}", status_code=502) from err

    def _http_post_form(self, url: str, form_data: Dict[str, Any]) -> Dict[str, Any]:
        encoded = urllib.parse.urlencode(form_data).encode("utf-8")
        req = urllib.request.Request(
            url,
            data=encoded,
            headers={
                "User-Agent": "MarketUp-Backend/1.0",
                "Content-Type": "application/x-www-form-urlencoded",
            },
            method="POST",
        )
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as err:
            body = err.read().decode("utf-8")
            logger.error(f"OAuth POST HTTP error {err.code}")
            try:
                parsed = json.loads(body)
                error_msg = parsed.get("error_message") or parsed.get("error", {}).get("message", body)
            except Exception:
                error_msg = body
            raise MetaOAuthError(f"OAuth error ({err.code}): {error_msg}", status_code=err.code) from err
        except Exception as err:
            logger.error("OAuth POST connection error")
            raise MetaOAuthError(f"Failed to connect to OAuth endpoint: {err}", status_code=502) from err

    # ---------- Separate Instagram Login OAuth Flow ----------
    def get_instagram_authorization_url(self, business_id: str, user_id: str) -> str:
        if not meta_settings.instagram_app_id:
            raise MetaOAuthError(
                "INSTAGRAM_APP_ID is not configured in backend environment.",
                status_code=500,
            )
        state = self.generate_state(business_id, user_id, platform="instagram")
        params = {
            "enable_fb_login": "0",
            "force_authentication": "1",
            "client_id": meta_settings.instagram_app_id,
            "redirect_uri": meta_settings.instagram_redirect_uri,
            "response_type": "code",
            "scope": ",".join(self.INSTAGRAM_SCOPES),
            "state": state,
        }
        return f"https://www.instagram.com/oauth/authorize?{urllib.parse.urlencode(params)}"

    def exchange_instagram_code_for_short_token(self, code: str) -> Tuple[str, str]:
        clean_code = code.rstrip("#_")
        data = self._http_post_form(
            "https://api.instagram.com/oauth/access_token",
            {
                "client_id": meta_settings.instagram_app_id,
                "client_secret": meta_settings.instagram_app_secret,
                "grant_type": "authorization_code",
                "redirect_uri": meta_settings.instagram_redirect_uri,
                "code": clean_code,
            },
        )
        token = data.get("access_token")
        ig_user_id = str(data.get("user_id") or "")
        if not token:
            raise MetaOAuthError("No access token returned by Instagram", status_code=400)
        return token, ig_user_id

    def exchange_instagram_for_long_lived_token(self, short_token: str) -> Tuple[str, int]:
        params = {
            "grant_type": "ig_exchange_token",
            "client_secret": meta_settings.instagram_app_secret,
            "access_token": short_token,
        }
        url = f"{meta_settings.instagram_graph_base_url}/access_token?{urllib.parse.urlencode(params)}"
        try:
            data = self._http_get(url)
        except MetaOAuthError:
            try:
                data = self._http_post_form(
                    f"{meta_settings.instagram_graph_base_url}/access_token",
                    params,
                )
            except MetaOAuthError as post_err:
                logger.warning(f"Long-lived Instagram token exchange failed ({post_err}); using short-lived token.")
                return short_token, 3600

        token = data.get("access_token")
        expires_in = data.get("expires_in", 5184000)
        if not token:
            logger.warning("Long-lived Instagram token response missing access_token; using short-lived token.")
            return short_token, 3600
        return token, expires_in

    def fetch_instagram_me(self, long_token: str, fallback_user_id: str = "") -> Dict[str, Any]:
        params = {
            "fields": "user_id,username,profile_picture_url",
            "access_token": long_token,
        }
        url = f"{meta_settings.instagram_graph_base_url}/{meta_settings.instagram_api_version}/me?{urllib.parse.urlencode(params)}"
        try:
            return self._http_get(url)
        except MetaOAuthError:
            # Fallback to minimal fields if profile_picture_url is rejected for this account/app
            fallback_params = {
                "fields": "user_id,username",
                "access_token": long_token,
            }
            fallback_url = f"{meta_settings.instagram_graph_base_url}/{meta_settings.instagram_api_version}/me?{urllib.parse.urlencode(fallback_params)}"
            try:
                return self._http_get(fallback_url)
            except MetaOAuthError as me_err:
                if fallback_user_id:
                    logger.warning(f"Instagram /me failed ({me_err}); using user_id from token response.")
                    return {"user_id": fallback_user_id, "username": f"instagram_{fallback_user_id[-6:]}"}
                raise

    def save_instagram_account(
        self,
        business_id: str,
        ig_profile: Dict[str, Any],
        long_token: str,
        expires_in: int,
        db: Session,
    ) -> SocialAccount:
        ig_id = str(ig_profile.get("user_id") or ig_profile.get("id") or "")
        if not ig_id:
            raise MetaOAuthError("Instagram profile did not return a user ID", status_code=400)

        username = ig_profile.get("username", f"ig_{ig_id[:6]}")
        account_name = f"@{username}" if not username.startswith("@") else username
        ig_pic = ig_profile.get("profile_picture_url")
        encrypted_token = encrypt_token(long_token)
        expires_at = utcnow() + timedelta(seconds=expires_in) if expires_in else None

        ig_account = db.query(SocialAccount).filter(
            SocialAccount.business_id == business_id,
            SocialAccount.platform == "instagram",
            SocialAccount.account_id == ig_id,
        ).first()

        if not ig_account:
            ig_account = SocialAccount(
                business_id=business_id,
                platform="instagram",
                account_id=ig_id,
                account_name=account_name,
                profile_picture_url=ig_pic,
                encrypted_access_token=encrypted_token,
                token_expires_at=expires_at,
                meta_page_id=None,  # Direct Instagram Login (uses graph.instagram.com)
                is_active=True,
            )
            db.add(ig_account)
        else:
            ig_account.account_name = account_name
            ig_account.profile_picture_url = ig_pic or ig_account.profile_picture_url
            ig_account.encrypted_access_token = encrypted_token
            ig_account.token_expires_at = expires_at
            ig_account.meta_page_id = None
            ig_account.is_active = True
            ig_account.updated_at = utcnow()

        db.commit()
        db.refresh(ig_account)
        return ig_account

    # ---------- Separate Facebook Login OAuth Flow ----------
    def get_facebook_authorization_url(self, business_id: str, user_id: str) -> str:
        app_id = meta_settings.effective_facebook_app_id
        if not app_id:
            raise MetaOAuthError(
                "FACEBOOK_APP_ID is not configured in backend environment.",
                status_code=500,
            )
        state = self.generate_state(business_id, user_id, platform="facebook")
        params = {
            "client_id": app_id,
            "redirect_uri": meta_settings.effective_facebook_redirect_uri,
            "state": state,
            "scope": ",".join(self.FACEBOOK_SCOPES),
            "response_type": "code",
        }
        base_url = f"https://www.facebook.com/{meta_settings.facebook_api_version}/dialog/oauth"
        return f"{base_url}?{urllib.parse.urlencode(params)}"

    def exchange_facebook_code_for_short_token(self, code: str) -> str:
        params = {
            "client_id": meta_settings.effective_facebook_app_id,
            "redirect_uri": meta_settings.effective_facebook_redirect_uri,
            "client_secret": meta_settings.effective_facebook_app_secret,
            "code": code,
        }
        url = f"{meta_settings.facebook_graph_base_url}/{meta_settings.facebook_api_version}/oauth/access_token?{urllib.parse.urlencode(params)}"
        data = self._http_get(url)
        token = data.get("access_token")
        if not token:
            raise MetaOAuthError("No access token returned by Facebook", status_code=400)
        return token

    def exchange_facebook_for_long_lived_token(self, short_token: str) -> Tuple[str, int]:
        params = {
            "grant_type": "fb_exchange_token",
            "client_id": meta_settings.effective_facebook_app_id,
            "client_secret": meta_settings.effective_facebook_app_secret,
            "fb_exchange_token": short_token,
        }
        url = f"{meta_settings.facebook_graph_base_url}/{meta_settings.facebook_api_version}/oauth/access_token?{urllib.parse.urlencode(params)}"
        data = self._http_get(url)
        token = data.get("access_token")
        expires_in = data.get("expires_in", 5184000)
        if not token:
            raise MetaOAuthError("Failed to obtain long-lived Facebook token", status_code=400)
        return token, expires_in

    def fetch_facebook_pages(self, long_lived_user_token: str) -> List[Dict[str, Any]]:
        fields = "id,name,access_token,picture{url}"
        params = {
            "fields": fields,
            "access_token": long_lived_user_token,
        }
        url = f"{meta_settings.facebook_graph_base_url}/{meta_settings.facebook_api_version}/me/accounts?{urllib.parse.urlencode(params)}"
        res = self._http_get(url)
        return res.get("data", [])

    def save_facebook_accounts(self, business_id: str, pages_data: List[Dict[str, Any]], db: Session) -> List[SocialAccount]:
        saved_accounts: List[SocialAccount] = []
        for page in pages_data:
            page_id = page.get("id")
            page_name = page.get("name", "Facebook Page")
            page_token = page.get("access_token")
            page_pic = page.get("picture", {}).get("data", {}).get("url")
            if not page_id or not page_token:
                continue

            encrypted_page_token = encrypt_token(page_token)
            fb_account = db.query(SocialAccount).filter(
                SocialAccount.business_id == business_id,
                SocialAccount.platform == "facebook",
                SocialAccount.account_id == page_id,
            ).first()

            if not fb_account:
                fb_account = SocialAccount(
                    business_id=business_id,
                    platform="facebook",
                    account_id=page_id,
                    account_name=page_name,
                    profile_picture_url=page_pic,
                    encrypted_access_token=encrypted_page_token,
                    meta_page_id=page_id,
                    is_active=True,
                )
                db.add(fb_account)
            else:
                fb_account.account_name = page_name
                fb_account.profile_picture_url = page_pic or fb_account.profile_picture_url
                fb_account.encrypted_access_token = encrypted_page_token
                fb_account.is_active = True
                fb_account.updated_at = utcnow()

            saved_accounts.append(fb_account)

        db.commit()
        return saved_accounts

    def exchange_code_for_short_token(self, code: str) -> str:
        params = {
            "client_id": meta_settings.meta_app_id,
            "redirect_uri": meta_settings.meta_redirect_uri,
            "client_secret": meta_settings.meta_app_secret,
            "code": code,
        }
        url = f"{meta_settings.meta_graph_base_url}/{meta_settings.meta_api_version}/oauth/access_token?{urllib.parse.urlencode(params)}"
        data = self._http_get(url)
        token = data.get("access_token")
        if not token:
            raise MetaOAuthError("No access token returned in code exchange", status_code=400)
        return token

    def exchange_for_long_lived_user_token(self, short_token: str) -> Tuple[str, int]:
        params = {
            "grant_type": "fb_exchange_token",
            "client_id": meta_settings.meta_app_id,
            "client_secret": meta_settings.meta_app_secret,
            "fb_exchange_token": short_token,
        }
        url = f"{meta_settings.meta_graph_base_url}/{meta_settings.meta_api_version}/oauth/access_token?{urllib.parse.urlencode(params)}"
        data = self._http_get(url)
        token = data.get("access_token")
        expires_in = data.get("expires_in", 5184000)  # Default 60 days
        if not token:
            raise MetaOAuthError("Failed to obtain long-lived user token", status_code=400)
        return token, expires_in

    def fetch_user_accounts(self, long_lived_user_token: str) -> List[Dict[str, Any]]:
        fields = "id,name,access_token,picture{url},instagram_business_account{id,username,name,profile_picture_url}"
        params = {
            "fields": fields,
            "access_token": long_lived_user_token,
        }
        url = f"{meta_settings.meta_graph_base_url}/{meta_settings.meta_api_version}/me/accounts?{urllib.parse.urlencode(params)}"
        res = self._http_get(url)
        return res.get("data", [])

    def fetch_instagram_profile(self, ig_id: str, page_token: str) -> Dict[str, Any]:
        fields = "id,username,name,profile_picture_url"
        params = {
            "fields": fields,
            "access_token": page_token,
        }
        url = f"{meta_settings.meta_graph_base_url}/{meta_settings.meta_api_version}/{ig_id}?{urllib.parse.urlencode(params)}"
        try:
            return self._http_get(url)
        except Exception as e:
            logger.warning(f"Failed to fetch IG profile details for {ig_id}: {e}")
            return {"id": ig_id, "username": f"instagram_{ig_id[:6]}"}

    def process_and_save_accounts(self, business_id: str, accounts_data: List[Dict[str, Any]], db: Session) -> List[SocialAccount]:
        saved_accounts: List[SocialAccount] = []

        for page in accounts_data:
            page_id = page.get("id")
            page_name = page.get("name", "Facebook Page")
            page_token = page.get("access_token")
            page_pic = page.get("picture", {}).get("data", {}).get("url")

            if not page_id or not page_token:
                continue

            encrypted_page_token = encrypt_token(page_token)

            # 1. Save / Update Facebook Page Account
            fb_account = db.query(SocialAccount).filter(
                SocialAccount.business_id == business_id,
                SocialAccount.platform == "facebook",
                SocialAccount.account_id == page_id,
            ).first()

            if not fb_account:
                fb_account = SocialAccount(
                    business_id=business_id,
                    platform="facebook",
                    account_id=page_id,
                    account_name=page_name,
                    profile_picture_url=page_pic,
                    encrypted_access_token=encrypted_page_token,
                    meta_page_id=page_id,
                    is_active=True,
                )
                db.add(fb_account)
            else:
                fb_account.account_name = page_name
                fb_account.profile_picture_url = page_pic or fb_account.profile_picture_url
                fb_account.encrypted_access_token = encrypted_page_token
                fb_account.is_active = True
                fb_account.updated_at = utcnow()

            saved_accounts.append(fb_account)

            # 2. Check for linked Instagram Business / Professional Account
            ig_data = page.get("instagram_business_account")
            if ig_data and ig_data.get("id"):
                ig_id = ig_data.get("id")
                ig_username = ig_data.get("username")
                ig_pic = ig_data.get("profile_picture_url")

                if not ig_username:
                    ig_profile = self.fetch_instagram_profile(ig_id, page_token)
                    ig_username = ig_profile.get("username", f"ig_{ig_id[:6]}")
                    ig_pic = ig_pic or ig_profile.get("profile_picture_url")

                account_name = f"@{ig_username}" if not ig_username.startswith("@") else ig_username

                ig_account = db.query(SocialAccount).filter(
                    SocialAccount.business_id == business_id,
                    SocialAccount.platform == "instagram",
                    SocialAccount.account_id == ig_id,
                ).first()

                if not ig_account:
                    ig_account = SocialAccount(
                        business_id=business_id,
                        platform="instagram",
                        account_id=ig_id,
                        account_name=account_name,
                        profile_picture_url=ig_pic,
                        encrypted_access_token=encrypted_page_token,  # Page token authorizes IG Graph API calls
                        meta_page_id=page_id,
                        is_active=True,
                    )
                    db.add(ig_account)
                else:
                    ig_account.account_name = account_name
                    ig_account.profile_picture_url = ig_pic or ig_account.profile_picture_url
                    ig_account.encrypted_access_token = encrypted_page_token
                    ig_account.meta_page_id = page_id
                    ig_account.is_active = True
                    ig_account.updated_at = utcnow()

                saved_accounts.append(ig_account)

        db.commit()
        return saved_accounts


meta_oauth_service = MetaOAuthService()
