from rest_framework.generics import ListAPIView
from rest_framework.permissions import AllowAny

from .models import Module
from .serializers import ModuleSerializer


class ModuleListView(ListAPIView):
    serializer_class = ModuleSerializer
    permission_classes = [AllowAny]

    def get_queryset(self):
        return Module.objects.filter(is_active=True)
