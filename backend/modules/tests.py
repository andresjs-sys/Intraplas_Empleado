from django.test import TestCase
from rest_framework.test import APIClient

from .models import Module


class ModuleListApiTests(TestCase):
    def setUp(self):
        self.client = APIClient()
        Module.objects.all().delete()

    def test_lists_active_modules_in_display_order(self):
        later = Module.objects.create(
            key="later",
            title="Más tarde",
            handler=Module.Handler.CONTENT,
            sort_order=20,
        )
        earlier = Module.objects.create(
            key="earlier",
            title="Primero",
            handler=Module.Handler.CONTENT,
            sort_order=10,
        )

        response = self.client.get("/api/modules/")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(
            [item["key"] for item in response.json()],
            [earlier.key, later.key],
        )

    def test_hides_inactive_modules(self):
        Module.objects.create(
            key="hidden",
            title="Oculto",
            handler=Module.Handler.CONTENT,
            is_active=False,
        )

        response = self.client.get("/api/modules/")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), [])

    def test_returns_module_presentation_and_handler_fields(self):
        Module.objects.create(
            key="dotacion",
            title="Dotación",
            category=Module.Category.MIXED,
            handler=Module.Handler.UNIFORMS,
            icon="🛍️",
            color="#FFF4E5",
        )

        response = self.client.get("/api/modules/")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(
            response.json()[0],
            {
                "key": "dotacion",
                "title": "Dotación",
                "description": "",
                "category": "mixed",
                "handler": "uniforms",
                "icon": "🛍️",
                "color": "#FFF4E5",
                "image_url": None,
                "sort_order": 0,
            },
        )

    def test_api_does_not_allow_module_changes(self):
        response = self.client.post(
            "/api/modules/",
            {"key": "new-module", "title": "Nuevo módulo"},
            format="json",
        )

        self.assertEqual(response.status_code, 405)


class ModuleAdminTests(TestCase):
    def test_module_admin_is_registered(self):
        from django.contrib import admin

        self.assertIn(Module, admin.site._registry)


class InitialModuleCatalogTests(TestCase):
    def test_initial_catalog_includes_modules_from_home_screen(self):
        self.assertEqual(Module.objects.count(), 15)
        self.assertTrue(Module.objects.filter(key="comunicados").exists())
