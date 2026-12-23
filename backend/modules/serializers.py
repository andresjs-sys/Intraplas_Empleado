from rest_framework import serializers

from .models import Module


class ModuleSerializer(serializers.ModelSerializer):
    image_url = serializers.SerializerMethodField()

    class Meta:
        model = Module
        fields = [
            "key",
            "title",
            "description",
            "category",
            "handler",
            "icon",
            "color",
            "image_url",
            "sort_order",
        ]

    def get_image_url(self, module):
        if not module.image:
            return None

        request = self.context.get("request")
        image_url = module.image.url
        return request.build_absolute_uri(image_url) if request else image_url
