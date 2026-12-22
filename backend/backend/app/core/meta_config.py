import os
from pydantic_settings import BaseSettings


class MetaSettings(BaseSettings):
    """
    Configuration settings for Meta Graph API integration, OAuth, and token security.
    Supports separate Instagram Login and Facebook Login app credentials.
    """
    # Legacy combined Meta credentials (kept as fallback for Facebook)
    meta_app_id: str = ""
    meta_app_secret: str = ""
    meta_redirect_uri: str = "http://localhost:8000/api/meta/oauth/callback"
    meta_api_version: str = "v22.0"
    meta_graph_base_url: str = "https://graph.facebook.com"

    # Separate Instagram Login API (api.instagram.com / graph.instagram.com)
    instagram_app_id: str = ""
    instagram_app_secret: str = ""
    instagram_redirect_uri: str = "http://localhost:8000/api/instagram/oauth/callback"
    instagram_api_version: str = "v22.0"
    instagram_graph_base_url: str = "https://graph.instagram.com"

    # Separate Facebook Login API (graph.facebook.com)
    facebook_app_id: str = ""
    facebook_app_secret: str = ""
    facebook_redirect_uri: str = "http://localhost:8000/api/facebook/oauth/callback"
    facebook_api_version: str = "v22.0"
    facebook_graph_base_url: str = "https://graph.facebook.com"

    @property
    def effective_facebook_app_id(self) -> str:
        return self.facebook_app_id or self.meta_app_id

    @property
    def effective_facebook_app_secret(self) -> str:
        return self.facebook_app_secret or self.meta_app_secret

    @property
    def effective_facebook_redirect_uri(self) -> str:
        return self.facebook_redirect_uri if self.facebook_app_id else self.meta_redirect_uri

    # Fernet key for encrypting social access tokens at rest (32 url-safe base64-encoded bytes).
    token_encryption_key: str = ""

    # Explicit development-only configuration flag for local image URL testing.
    # Defaults to False. Production environments must keep this False to reject localhost/private IPs.
    allow_local_image_dev: bool = False

    # Public Base URL for hosting images accessed by Meta Graph API servers
    media_public_base_url: str = "http://localhost:8000"
    media_storage_dir: str = "./hosted_media"

    class Config:
        env_file = ".env"
        extra = "ignore"


meta_settings = MetaSettings()
