import base64
import unittest
from unittest.mock import patch
from fastapi import FastAPI
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

from app.db import Base
from app.models import User, Business, Post
from app.meta_models import SocialAccount, PublishJob
from app.core.meta_config import meta_settings
from app.services.image_hosting_service import image_hosting_service
from app.services.publishing_scheduler_service import publishing_scheduler_service
from app.routers.media_server import router as media_router

TEST_SQLALCHEMY_DATABASE_URL = "sqlite:///:memory:"
engine = create_engine(
    TEST_SQLALCHEMY_DATABASE_URL,
    connect_args={"check_same_thread": False},
    poolclass=StaticPool
)
TestingSessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

app = FastAPI()
app.include_router(media_router)


class TestMediaHostingFlow(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        Base.metadata.create_all(bind=engine)
        cls.client = TestClient(app)

    def setUp(self):
        self.db = TestingSessionLocal()

        self.user = User(email="mediatest@example.com", password_hash="dummy")
        self.db.add(self.user)
        self.db.commit()

        self.business = Business(
            user_id=self.user.id,
            business_name="Media Test Cafe",
            sector="Food",
        )
        self.db.add(self.business)
        self.db.commit()

        self.account = SocialAccount(
            business_id=self.business.id,
            platform="facebook",
            account_id="page-12345",
            account_name="Test Page",
            encrypted_access_token="dummy-encrypted-token",
            is_active=True,
        )
        self.db.add(self.account)
        self.db.commit()

        # Approved post
        self.png_base64 = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
        self.post = Post(
            business_id=self.business.id,
            caption="Test Caption for Request-to-Worker Integration",
            image_prompt="Fallback prompt text",
            status="approved",
        )
        self.db.add(self.post)
        self.db.commit()

    def tearDown(self):
        self.db.query(PublishJob).delete()
        self.db.query(Post).delete()
        self.db.query(SocialAccount).delete()
        self.db.query(Business).delete()
        self.db.query(User).delete()
        self.db.commit()
        self.db.close()

    @patch.object(meta_settings, "allow_local_image_dev", True)
    def test_direct_base64_image_hosting_flow(self):
        """Test direct base64 image resolution and media serving."""
        public_url = image_hosting_service.prepare_public_image_url(
            image_source=self.png_base64,
            filename_prefix=f"post_{self.post.id[:8]}",
        )
        self.assertTrue(public_url.startswith("http"))
        self.assertIn("/public/media/", public_url)

        relative_path = public_url.partition("/public/media/")[2]
        response = self.client.get(f"/public/media/{relative_path}")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.headers["content-type"], "image/png")
        self.assertTrue(len(response.content) > 0)

    @patch.object(meta_settings, "allow_local_image_dev", True)
    def test_request_to_worker_image_integration(self):
        """
        Integration test verifying that passing Base64 custom_image_url through
        publishing_scheduler_service.create_publish_jobs decodes the exact image,
        hosts it via media server, assigns it to PublishJob.image_url, and serves
        matching bytes without falling back to image_prompt.
        """
        jobs = publishing_scheduler_service.create_publish_jobs(
            post_id=self.post.id,
            target_account_ids=[self.account.id],
            scheduled_at=None,
            business_id=self.business.id,
            db=self.db,
            custom_image_url=self.png_base64,
        )
        self.assertEqual(len(jobs), 1)
        job = jobs[0]

        self.assertTrue(job.image_url.startswith("http"))
        self.assertIn("/public/media/", job.image_url)
        self.assertNotIn("Fallback prompt text", job.image_url)

        relative_path = job.image_url.partition("/public/media/")[2]
        response = self.client.get(f"/public/media/{relative_path}")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.headers["content-type"], "image/png")

        expected_bytes = base64.b64decode(self.png_base64.split("base64,")[1])
        self.assertEqual(response.content, expected_bytes)


if __name__ == "__main__":
    unittest.main()
