from django.db import migrations


MODULES = [
    ("vacaciones", "Vacaciones", "request", "vacations", "🏖️", "#E6F4EA"),
    ("permiso", "Permiso", "request", "paid_leave", "⏱️", "#EAF2FF"),
    ("incapacidad", "Incapacidad", "request", "disability", "🩺", "#FDECEC"),
    ("cesantias", "Cesantías", "request", "severance", "🏠", "#FFF4E5"),
    ("certificado", "Certificado", "request", "certificate", "📜", "#F4ECFF"),
    ("desprendible", "Desprendible", "consultation", "payslips", "💵", "#E8F7F1"),
    ("aux-encargo", "Aux. encargo", "request", "transport", "🚌", "#EAF2FF"),
    ("mi-bici", "Mi bici", "mixed", "bike", "🚲", "#E6F4EA"),
    ("epp-elementos", "EPP y elementos", "request", "epp", "🧤", "#FFF4E5"),
    ("dotacion", "Dotación", "mixed", "uniforms", "🛍️", "#F4ECFF"),
    ("mis-descuentos", "Mis descuentos", "consultation", "discounts", "📉", "#EAF2FF"),
    ("comites", "Comités", "mixed", "committees", "🛡️", "#E8F7F1"),
    ("mis-datos", "Mis datos", "mixed", "personal_data", "🪪", "#FFF4E5"),
    ("documentos", "Documentos", "consultation", "documents", "📁", "#EAF2FF"),
    ("comunicados", "Comunicados", "information", "content", "📣", "#FFF4E5"),
]


def create_initial_modules(apps, schema_editor):
    Module = apps.get_model("modules", "Module")
    Module.objects.bulk_create(
        [
            Module(
                key=key,
                title=title,
                category=category,
                handler=handler,
                icon=icon,
                color=color,
                sort_order=order,
            )
            for order, (key, title, category, handler, icon, color) in enumerate(MODULES)
        ]
    )


def remove_initial_modules(apps, schema_editor):
    Module = apps.get_model("modules", "Module")
    Module.objects.filter(key__in=[module[0] for module in MODULES]).delete()


class Migration(migrations.Migration):
    dependencies = [
        ("modules", "0001_initial"),
    ]

    operations = [
        migrations.RunPython(create_initial_modules, remove_initial_modules),
    ]
