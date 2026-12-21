import unittest
from fastapi import FastAPI
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

from app.db import Base, get_db
from app.models import User, Business, Post
from app.core.security import create_access_token, hash_password
from app.routers.business import router as business_router
from app.routers.meta_oauth import router as meta_oauth_router
from app.routers.publishing import router as publishing_router

TEST_SQLALCHEMY_DATABASE_URL = "sqlite:///:memory:"
engine = create_engine(
    TEST_SQLALCHEMY_DATABASE_URL,
    connect_args={"check_same_thread": False},
    poolclass=StaticPool
)
TestingSessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

app = FastAPI()
app.include_router(business_router)
app.include_router(meta_oauth_router)
app.include_router(publishing_router)


def override_get_db():
    db = TestingSessionLocal()
    try:
        yield db
    finally:
        db.close()


app.dependency_overrides[get_db] = override_get_db


class TestBusinessOneToOne(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        Base.metadata.create_all(bind=engine)
        cls.client = TestClient(app)

    def setUp(self):
        self.db = TestingSessionLocal()

        self.user1 = User(email="user1@example.com", password_hash=hash_password("Password123!"))
        self.user2 = User(email="user2@example.com", password_hash=hash_password("Password123!"))
        self.db.add(self.user1)
        self.db.add(self.user2)
        self.db.commit()
        self.db.refresh(self.user1)
        self.db.refresh(self.user2)

        self.token1 = create_access_token(self.user1.id)
        self.token2 = create_access_token(self.user2.id)

    def tearDown(self):
        self.db.query(Post).delete()
        self.db.query(Business).delete()
        self.db.query(User).delete()
        self.db.commit()
        self.db.close()

    def test_new_user_without_business_returns_404_onboarding_prompt(self):
        """User without business profile receives 404 with onboarding detail."""
        res = self.client.get("/businesses/me", headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res.status_code, 404)
        self.assertEqual(res.json()["detail"], "Complete business profile onboarding first")

        # Social endpoints also return 404 onboarding detail
        res_social = self.client.get("/api/social/accounts", headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res_social.status_code, 404)
        self.assertEqual(res_social.json()["detail"], "Complete business profile onboarding first")

    def test_business_creation_and_retrieval_flow(self):
        """User can create exactly one business profile and retrieve it."""
        payload = {
            "business_name": "User 1 Bakery",
            "sector": "Food",
            "city": "Sydney"
        }
        res_create = self.client.post("/businesses", json=payload, headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res_create.status_code, 201)
        b_data = res_create.json()
        self.assertEqual(b_data["business_name"], "User 1 Bakery")

        # GET /businesses/me returns created business
        res_get = self.client.get("/businesses/me", headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res_get.status_code, 200)
        self.assertEqual(res_get.json()["id"], b_data["id"])

    def test_duplicate_business_creation_prevention(self):
        """User cannot create a second business profile."""
        payload = {
            "business_name": "First Business",
            "sector": "Retail"
        }
        res1 = self.client.post("/businesses", json=payload, headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res1.status_code, 201)

        # Attempting second creation returns 400
        payload2 = {
            "business_name": "Second Business",
            "sector": "Services"
        }
        res2 = self.client.post("/businesses", json=payload2, headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res2.status_code, 400)
        self.assertEqual(res2.json()["detail"], "Business profile already exists for this user")

    def test_business_profile_update(self):
        """User can update their business profile via PATCH /businesses/me or PUT /businesses/me."""
        payload = {
            "business_name": "Initial Name",
            "sector": "Tech"
        }
        self.client.post("/businesses", json=payload, headers={"Authorization": f"Bearer {self.token1}"})

        update_payload = {
            "business_name": "Updated Tech Cafe",
            "sector": "Hospitality",
            "city": "Melbourne"
        }
        res_patch = self.client.patch("/businesses/me", json=update_payload, headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res_patch.status_code, 200)
        self.assertEqual(res_patch.json()["business_name"], "Updated Tech Cafe")
        self.assertEqual(res_patch.json()["city"], "Melbourne")

        res_put = self.client.put("/businesses/me", json=update_payload, headers={"Authorization": f"Bearer {self.token1}"})
        self.assertEqual(res_put.status_code, 200)

    def test_cross_user_isolation(self):
        """User 2 cannot view or modify User 1's business profile."""
        payload = {
            "business_name": "User 1 Business",
            "sector": "Finance"
        }
        self.client.post("/businesses", json=payload, headers={"Authorization": f"Bearer {self.token1}"})

        # User 2 calling /businesses/me receives 404 (does not see User 1's business)
        res_user2 = self.client.get("/businesses/me", headers={"Authorization": f"Bearer {self.token2}"})
        self.assertEqual(res_user2.status_code, 404)


if __name__ == "__main__":
    unittest.main()
