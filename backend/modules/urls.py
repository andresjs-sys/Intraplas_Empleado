from django.urls import path

from .views import ModuleListView


urlpatterns = [
    path("modules/", ModuleListView.as_view(), name="module-list"),
]
