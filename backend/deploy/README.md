# Despliegue en el servidor Intraplas

Esta configuración publica Django y FastAPI bajo `http://181.48.114.84:5001/`:

- `/admin/` y `/api/modules/` se envían a Django en `127.0.0.1:8001`.
- `/api/auth/`, `/api/turnos/` y `/api/health` se envían a FastAPI en `127.0.0.1:5002`.
- Nginx es el único proceso que debe escuchar públicamente en el puerto `5001`.

## Advertencia de transporte

Esta configuración usa HTTP porque el servidor se va a publicar por IP sin dominio.
El panel administrativo y el inicio de sesión de la app transmiten credenciales sin
cifrado. No se debe usar esta configuración en producción con credenciales reales
hasta habilitar HTTPS.

## Django

Desde `/var/www/html/valeras_intra/api_portal_app/backend`, crea el entorno virtual
e instala `requirements.txt`:

```bash
python3 -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
```

Configura `/etc/intraplas/django.env` para el servicio con:

```ini
DJANGO_DEBUG=false
DJANGO_SECRET_KEY=<clave-aleatoria-larga>
DJANGO_ALLOWED_HOSTS=181.48.114.84,localhost,127.0.0.1
```

Restringe los permisos del archivo de entorno (por ejemplo, propietario `root` y
modo `640`). No guardes la clave secreta en el repositorio.

Con el entorno virtual activado:

```bash
python manage.py migrate
python manage.py collectstatic --noinput
```

Conserva `db.sqlite3` y `media/` en almacenamiento persistente, y da al usuario del
servicio Django permisos de escritura sobre ellos. No sobrescribas una base de datos
del panel ya existente al copiar el código; respáldala y traslada también `media/`
si ahí están los módulos e imágenes actuales. Ejecuta `createsuperuser` solo si aún
no hay una cuenta administrativa.

Ejecuta Django con Gunicorn enlazado solo a loopback:

```bash
gunicorn config.wsgi:application --bind 127.0.0.1:8001 --workers 2
```

No uses `manage.py runserver` para el despliegue.

Instala `systemd/intraplas-django.service` en
`/etc/systemd/system/intraplas-django.service`, luego habilita el servicio:

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now intraplas-django
```

## FastAPI

La instancia FastAPI existente debe dejar de enlazarse a `0.0.0.0:5001` y escuchar
solo en `127.0.0.1:5002`. Por ejemplo, desde el directorio que contiene `bd.py` y
usando el mismo entorno Python que tiene instaladas sus dependencias:

```bash
python -m uvicorn bd:app --host 127.0.0.1 --port 5002
```

Configura el servicio que actualmente inicia FastAPI para ejecutar ese comando y
conserva las dependencias y la configuración PostgreSQL que ya necesita la API. No
inicies a la vez esta instancia y el proceso antiguo que ocupa públicamente el
puerto `5001`.

## Nginx

Copia `nginx/intraplas-api.conf` a `/etc/nginx/sites-available/intraplas-api` y
activa ese sitio con un enlace en `sites-enabled`. Valida y recarga Nginx:

```bash
sudo nginx -t
sudo systemctl reload nginx
```

Primero confirma que Django escucha en `127.0.0.1:8001` y FastAPI en
`127.0.0.1:5002`. Detén el proceso FastAPI que actualmente ocupa el puerto público
`5001`, y solo entonces activa Nginx. Nginx debe ser el único proceso enlazado a
ese puerto; permite `5001` en el firewall y bloquea el acceso público directo a
`8001` y `5002`.

## App Android

La URL predeterminada del catálogo se configura en `app/build.gradle.kts` como
`http://181.48.114.84:5001/`, por lo que todas las APIs de la app quedan bajo el
mismo punto de entrada público. Para desarrollo local con el emulador, sobrescribe
el valor al compilar:

```powershell
.\gradlew.bat :app:assembleDebug -PmodulesApiBaseUrl=http://10.0.2.2:8001/
```
