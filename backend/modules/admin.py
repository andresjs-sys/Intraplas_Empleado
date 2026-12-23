from django.contrib import admin
from django.utils.html import format_html

from .models import Module


admin.site.site_header = "Intraplas | Administración"
admin.site.site_title = "Administración Intraplas"
admin.site.index_title = "Gestión del catálogo de módulos"


@admin.register(Module)
class ModuleAdmin(admin.ModelAdmin):
    list_display = (
        "title",
        "key",
        "category",
        "handler",
        "color_swatch",
        "sort_order",
        "is_active",
    )
    list_display_links = ("title",)
    list_editable = ("sort_order", "is_active")
    list_filter = ("category", "handler", "is_active")
    search_fields = ("title", "key", "description")
    prepopulated_fields = {"key": ("title",)}
    fieldsets = (
        (
            "Contenido",
            {
                "fields": (
                    "title",
                    "key",
                    "description",
                    "category",
                    "handler",
                ),
            },
        ),
        (
            "Presentación",
            {
                "fields": (
                    "icon",
                    "color",
                    "image",
                    "sort_order",
                    "is_active",
                ),
            },
        ),
    )

    @admin.display(description="Color")
    def color_swatch(self, module):
        return format_html(
            '<span style="display:inline-block;width:2em;height:1.2em;'
            'background:{};border:1px solid #999;border-radius:4px;"></span>',
            module.color,
        )
