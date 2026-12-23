from django.core.validators import RegexValidator
from django.db import models


class Module(models.Model):
    class Category(models.TextChoices):
        CONSULTATION = "consultation", "Consulta"
        REQUEST = "request", "Solicitud"
        MIXED = "mixed", "Consulta y solicitud"
        INFORMATION = "information", "Información"

    class Handler(models.TextChoices):
        CONTENT = "content", "Contenido configurable"
        VACATIONS = "vacations", "Vacaciones"
        PAID_LEAVE = "paid_leave", "Permiso"
        DISABILITY = "disability", "Incapacidad"
        SEVERANCE = "severance", "Cesantías"
        CERTIFICATE = "certificate", "Certificado"
        PAYSLIPS = "payslips", "Desprendibles"
        TRANSPORT = "transport", "Auxilio de transporte"
        BIKE = "bike", "Mi bici"
        EPP = "epp", "EPP y elementos"
        UNIFORMS = "uniforms", "Dotación"
        DISCOUNTS = "discounts", "Descuentos"
        COMMITTEES = "committees", "Comités"
        PERSONAL_DATA = "personal_data", "Mis datos"
        DOCUMENTS = "documents", "Documentos"
        ANNOUNCEMENTS = "announcements", "Comunicados"

    key = models.SlugField(
        max_length=60,
        unique=True,
        help_text="Identificador estable consumido por la app.",
    )
    title = models.CharField(max_length=80, verbose_name="nombre")
    description = models.TextField(blank=True, verbose_name="descripción")
    category = models.CharField(
        max_length=20,
        choices=Category.choices,
        default=Category.INFORMATION,
        verbose_name="tipo",
    )
    handler = models.CharField(
        max_length=24,
        choices=Handler.choices,
        default=Handler.CONTENT,
        verbose_name="comportamiento en la app",
        help_text=(
            "Los comportamientos son pantallas incluidas en la app. "
            "Usa Contenido configurable para módulos informativos nuevos."
        ),
    )
    icon = models.CharField(
        max_length=24,
        default="📌",
        verbose_name="icono",
        help_text="Emoji mostrado cuando no se carga una imagen.",
    )
    color = models.CharField(
        max_length=7,
        default="#FFFFFF",
        validators=[
            RegexValidator(
                regex=r"^#[0-9A-Fa-f]{6}$",
                message="Ingresa un color hexadecimal como #2A6F97.",
            ),
        ],
        verbose_name="color",
    )
    image = models.ImageField(
        upload_to="modules/",
        blank=True,
        null=True,
        verbose_name="imagen",
    )
    sort_order = models.PositiveIntegerField(default=0, verbose_name="orden")
    is_active = models.BooleanField(default=True, verbose_name="visible en la app")

    class Meta:
        ordering = ["sort_order", "title"]
        verbose_name = "módulo"
        verbose_name_plural = "módulos"

    def __str__(self):
        return self.title
