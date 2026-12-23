# Backend de módulos

API y panel de administración para configurar el catálogo de módulos de la app.

## Desarrollo local

Desde esta carpeta:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python manage.py migrate
python manage.py createsuperuser
```

El panel queda en `/admin/` y el catálogo de solo lectura en `/api/modules/`.
La API devuelve únicamente módulos activos, ordenados por `sort_order` y nombre.
El panel permite editar nombre, comportamiento, icono, color, imagen, orden y
visibilidad.

La app Android usa `http://10.0.2.2:8000/` por defecto para conectarse al servidor
local desde el emulador. Para probar en un teléfono conectado a la misma Wi-Fi,
configura `modulesApiBaseUrl` con la IP del equipo que ejecuta Django y permite
esa IP en `DJANGO_ALLOWED_HOSTS`. La IP local de este equipo es actualmente
`172.28.26.128`; puede cambiar según la red Wi-Fi. Esta dirección local no es
accesible desde datos móviles ni desde redes externas.

En PowerShell, desde la carpeta `backend`, permite la IP actual del equipo
(reemplázala si `ipconfig` muestra otra), y luego inicia el servidor:

```powershell
$env:DJANGO_ALLOWED_HOSTS = "localhost,127.0.0.1,10.0.2.2,172.28.26.128"
python manage.py runserver 0.0.0.0:8001
```

Si el servidor ya estaba ejecutándose, detenlo con `Ctrl+C` y vuelve a iniciarlo
después de configurar `DJANGO_ALLOWED_HOSTS`. El dispositivo y el computador
deben estar conectados a la misma red.

Desde la raíz del proyecto Android, instala la app en el teléfono conectado por
USB con la IP local del computador en la URL de la API:

```powershell
.\gradlew.bat installDebug -PmodulesApiBaseUrl=http://172.28.26.128:8001/
```

Para acceder desde cualquier red o con datos móviles, se debe desplegar Django
en un servidor público y asignarle un dominio con HTTPS. Usa ese dominio como
`modulesApiBaseUrl`, por ejemplo `https://api.empresa.com/`. No uses una IP
privada `172.x.x.x`, `192.168.x.x` ni el servidor de desarrollo `runserver`
para este caso. La API de turnos existente en el puerto 5001 es un servicio
distinto: el catálogo Django debe estar desplegado y publicado en la URL que se
configure en la app.

Para publicar el servicio se deben configurar `DJANGO_SECRET_KEY`,
`DJANGO_DEBUG=false` y `DJANGO_ALLOWED_HOSTS`. La base de datos SQLite y el
almacenamiento local de imágenes sirven para desarrollo; producción debe
configurar una base de datos y almacenamiento persistente adecuados.
