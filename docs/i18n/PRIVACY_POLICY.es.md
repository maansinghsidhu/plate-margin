# Política de Privacidad — PlateMargin

**Fecha de entrada en vigor:** 27 de diciembre de 2026  
**Desarrollador:** Northfield Software LTD (Maani Singh)  
**Dirección:** 89 Queens Head Road, Birmingham, Reino Unido  
**Correo de contacto:** maanindersinghsidhu@gmail.com  
**Teléfono:** +447821354276

## 1. Almacenamiento Local Sin Conexión
PlateMargin guarda tus ingredientes de proveedores, subrecetas, platos del menú y preferencias localmente en tu dispositivo mediante Android Room y DataStore. No se requiere ninguna cuenta para usar las funciones básicas de costos, rendimiento o exportación CSV.

## 2. Sincronización en la Nube e Inicio de Sesión con Google (Opcional)
Si decides iniciar sesión con Google en los ajustes de Estudio para la copia de seguridad en la nube Pro, tu correo electrónico e ID de usuario de Firebase se usan únicamente para autenticar tu sesión aislada por inquilino y guardar tu catálogo de cocina en Cloud Firestore (`fleet-02-maani` / base de datos `plate-margin`) bajo `/users/{uid}/`.

## 3. Lector de Facturas Gemini 2.5 Flash (Pro)
Cuando envías explícitamente una foto de factura o texto de partidas a la herramienta OCR de Facturas Pro, el contenido se envía a Firebase AI Logic (`gemini-2.5-flash`) únicamente para extraer tamaños de envase y precios de ingredientes. PlateMargin no accede en segundo plano a tu cámara ni a tu galería y no solicita permisos de ejecución peligrosos (usa el selector de fotos sin permisos de Android).

## 4. Facturación de Google Play
Las suscripciones y desbloqueos vitalicios en la app son procesados de forma segura por Google Play Billing. Northfield Software LTD nunca recibe ni almacena los datos de tu tarjeta de pago.

## 5. Eliminación de Datos y Soporte
Puedes eliminar los registros locales en cualquier momento dentro de la app o solicitar la eliminación de datos en la nube escribiendo a `maanindersinghsidhu@gmail.com`.
