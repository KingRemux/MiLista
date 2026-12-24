# Mi Lista

Bloc de notas de compras minimalista y moderno hecho en **Android nativo (Kotlin + Jetpack Compose + Material 3)**.

## Funciones principales
- Lista de productos con miniatura de imagen (galería o cámara), nombre y precio.
- Total general que se recalcula automáticamente con animación al agregar, editar o eliminar.
- Formato de moneda con separador de miles (`.`) y dos decimales (`,`), aceptando coma o punto decimal al ingresar precios.
- Deslizar hacia un lado para eliminar con diálogo de confirmación.
- Guardar la lista completa como nota en una carpeta local (conservando copias de las imágenes en almacenamiento interno).
- Carpeta de notas ordenadas por fecha, con edición completa de cada nota y borrado.
- Historial de totales por día, semana y mes con gráfico de barras animado hecho en Compose `Canvas`.
- 100% offline: sin internet ni cuentas (Room + DataStore + almacenamiento interno).

## Personalización
- Nombre de la app editable ("Mi Lista" por defecto).
- Modo Claro, Oscuro o Sistema.
- Paleta de colores de acento y escala de tamaño de texto.
- Fuentes del sistema o importación de archivos `.ttf` / `.otf`.
- Fondo personalizado: imagen estática, GIF animado o video en bucle (silenciado por defecto, con pausa automática al pasar a segundo plano), con opacidad y desenfoque ajustables.
- Pantalla de inicio modular: mostrar, ocultar y reordenar secciones.

## Compilación
```bash
gradle testDebugUnitTest assembleDebug
```
El APK generado se encuentra en `app/build/outputs/apk/debug/app-debug.apk`.
