import logging
from typing import List
from fastapi import APIRouter, Depends, HTTPException, Query, status
from fastapi.responses import HTMLResponse
from sqlalchemy.orm import Session

from app.db import get_db
from app.core.deps import get_current_user
from app.models import User, Business
from app.meta_models import SocialAccount
from app.publishing_schemas import (
    MetaAuthorizeResponse,
    SocialAccountResponse,
    ConnectedAccountsListResponse,
)
from app.services.meta_oauth_service import meta_oauth_service, MetaOAuthError

router = APIRouter(prefix="/api", tags=["meta-oauth"])
logger = logging.getLogger(__name__)


def _get_business_or_404(db: Session, user: User) -> Business:
    business = db.query(Business).filter(Business.user_id == user.id).first()
    if not business:
        raise HTTPException(status_code=404, detail="Complete business profile onboarding first")
    return business


def _oauth_success_html(title: str, business_name: str, account_names: str) -> HTMLResponse:
    html_content = f"""
    <html>
        <head><title>{title}</title></head>
        <body style="font-family: sans-serif; text-align: center; padding: 40px;">
            <h2 style="color: #4CAF50;">{title}</h2>
            <p>Connected for {business_name}: <strong>{account_names or 'No new accounts found'}</strong></p>
            <p>You can close this window and return to MarketUp.</p>
        </body>
    </html>
    """
    return HTMLResponse(content=html_content, status_code=200)


@router.get("/instagram/oauth/authorize", response_model=MetaAuthorizeResponse)
def get_instagram_authorize_url(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
):
    business = _get_business_or_404(db, current_user)
    try:
        auth_url = meta_oauth_service.get_instagram_authorization_url(business_id=business.id, user_id=current_user.id)
        return MetaAuthorizeResponse(authorization_url=auth_url)
    except MetaOAuthError as e:
        raise HTTPException(status_code=e.status_code, detail=str(e)) from e


@router.get("/instagram/oauth/callback")
def instagram_oauth_callback(
    code: str = Query(..., description="Authorization code from Instagram"),
    state: str = Query(..., description="State parameter containing business session details"),
    db: Session = Depends(get_db),
):
    try:
        business_id, user_id = meta_oauth_service.parse_state(state, db, platform="instagram")
        business = db.query(Business).filter(Business.id == business_id).first()
        if not business:
            raise HTTPException(status_code=404, detail="Business not found")
        if business.user_id != user_id:
            raise HTTPException(status_code=403, detail="OAuth authorization state mismatch: User does not own this business")

        short_token, ig_user_id = meta_oauth_service.exchange_instagram_code_for_short_token(code)
        long_token, expires_in = meta_oauth_service.exchange_instagram_for_long_lived_token(short_token)
        ig_profile = meta_oauth_service.fetch_instagram_me(long_token, fallback_user_id=ig_user_id)
        saved_account = meta_oauth_service.save_instagram_account(
            business_id=business.id,
            ig_profile=ig_profile,
            long_token=long_token,
            expires_in=expires_in,
            db=db,
        )
        return _oauth_success_html("Instagram Connected Successfully!", business.business_name, saved_account.account_name)
    except MetaOAuthError as e:
        logger.error(f"Instagram OAuth callback failed: {e}")
        raise HTTPException(status_code=e.status_code, detail=str(e)) from e
    except HTTPException:
        raise
    except Exception as exc:
        logger.exception("Unexpected error during Instagram OAuth callback")
        raise HTTPException(status_code=500, detail="Instagram OAuth callback processing failed") from exc


@router.get("/facebook/oauth/authorize", response_model=MetaAuthorizeResponse)
def get_facebook_authorize_url(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
):
    business = _get_business_or_404(db, current_user)
    try:
        auth_url = meta_oauth_service.get_facebook_authorization_url(business_id=business.id, user_id=current_user.id)
        return MetaAuthorizeResponse(authorization_url=auth_url)
    except MetaOAuthError as e:
        raise HTTPException(status_code=e.status_code, detail=str(e)) from e


@router.get("/facebook/oauth/callback")
def facebook_oauth_callback(
    code: str = Query(..., description="Authorization code from Facebook"),
    state: str = Query(..., description="State parameter containing business session details"),
    db: Session = Depends(get_db),
):
    try:
        business_id, user_id = meta_oauth_service.parse_state(state, db, platform="facebook")
        business = db.query(Business).filter(Business.id == business_id).first()
        if not business:
            raise HTTPException(status_code=404, detail="Business not found")
        if business.user_id != user_id:
            raise HTTPException(status_code=403, detail="OAuth authorization state mismatch: User does not own this business")

        short_token = meta_oauth_service.exchange_facebook_code_for_short_token(code)
        long_token, _ = meta_oauth_service.exchange_facebook_for_long_lived_token(short_token)
        pages_data = meta_oauth_service.fetch_facebook_pages(long_token)
        saved_accounts = meta_oauth_service.save_facebook_accounts(
            business_id=business.id,
            pages_data=pages_data,
            db=db,
        )
        account_names = ", ".join(a.account_name for a in saved_accounts)
        return _oauth_success_html("Facebook Connected Successfully!", business.business_name, account_names)
    except MetaOAuthError as e:
        logger.error(f"Facebook OAuth callback failed: {e}")
        raise HTTPException(status_code=e.status_code, detail=str(e)) from e
    except HTTPException:
        raise
    except Exception as exc:
        logger.exception("Unexpected error during Facebook OAuth callback")
        raise HTTPException(status_code=500, detail="Facebook OAuth callback processing failed") from exc


@router.get("/meta/oauth/authorize", response_model=MetaAuthorizeResponse)
def get_meta_authorize_url(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
):
    business = _get_business_or_404(db, current_user)
    auth_url = meta_oauth_service.get_authorization_url(business_id=business.id, user_id=current_user.id)
    return MetaAuthorizeResponse(authorization_url=auth_url)


@router.get("/meta/oauth/callback")
def meta_oauth_callback(
    code: str = Query(..., description="Authorization code from Meta"),
    state: str = Query(..., description="State parameter containing business session details"),
    db: Session = Depends(get_db),
):
    try:
        business_id, user_id = meta_oauth_service.parse_state(state, db)

        # Verify business exists and authenticated user owns the business
        business = db.query(Business).filter(Business.id == business_id).first()
        if not business:
            raise HTTPException(status_code=404, detail="Business not found")

        if business.user_id != user_id:
            raise HTTPException(status_code=403, detail="OAuth authorization state mismatch: User does not own this business")

        # Step 1: Exchange code for short-lived token
        short_token = meta_oauth_service.exchange_code_for_short_token(code)

        # Step 2: Exchange for long-lived user token (60 days)
        long_token, _ = meta_oauth_service.exchange_for_long_lived_user_token(short_token)

        # Step 3: Fetch pages and linked Instagram accounts
        accounts_data = meta_oauth_service.fetch_user_accounts(long_token)

        # Step 4: Process and save connected accounts
        saved_accounts = meta_oauth_service.process_and_save_accounts(
            business_id=business.id,
            accounts_data=accounts_data,
            db=db,
        )

        account_names = ", ".join(a.account_name for a in saved_accounts)
        html_content = f"""
        <html>
            <head><title>Meta Accounts Connected</title></head>
            <body style="font-family: sans-serif; text-align: center; padding: 40px;">
                <h2 style="color: #4CAF50;">Accounts Connected Successfully!</h2>
                <p>Connected accounts for {business.business_name}: <strong>{account_names or 'No new accounts found'}</strong></p>
                <p>You can close this window and return to MarketUp.</p>
            </body>
        </html>
        """
        return HTMLResponse(content=html_content, status_code=200)

    except MetaOAuthError as e:
        logger.error(f"OAuth callback failed: {e}")
        raise HTTPException(status_code=e.status_code, detail=str(e)) from e
    except HTTPException:
        raise
    except Exception as exc:
        logger.exception("Unexpected error during Meta OAuth callback")
        raise HTTPException(status_code=500, detail="OAuth callback processing failed") from exc


@router.get("/social/accounts", response_model=ConnectedAccountsListResponse)
def list_connected_accounts(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
):
    business = _get_business_or_404(db, current_user)
    accounts = db.query(SocialAccount).filter(
        SocialAccount.business_id == business.id,
        SocialAccount.is_active == True,
    ).order_by(SocialAccount.created_at.desc()).all()

    return ConnectedAccountsListResponse(
        accounts=[SocialAccountResponse.model_validate(a) for a in accounts]
    )


@router.delete("/social/accounts/{account_id}", status_code=204)
def disconnect_account(
    account_id: str,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
):
    business = _get_business_or_404(db, current_user)
    account = db.query(SocialAccount).filter(
        SocialAccount.id == account_id,
        SocialAccount.business_id == business.id,
    ).first()

    if not account:
        raise HTTPException(status_code=404, detail="Social account not found")

    account.is_active = False
    db.commit()
    return None
