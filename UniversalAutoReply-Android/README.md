# Universal AutoReply v2 (Android + Arquitectura Hexagonal)

Mejoras incluidas en la v2:
- **Contactos reales del teléfono (`READ_CONTACTS`)** con selector visual buscable y audiencia estilo WhatsApp: *Todos*, *Mis contactos*, *Mis contactos excepto...* y *Nadie*.
- **Notificación persistente de estado activo** (`POST_NOTIFICATIONS`) con botón rápido **Pausar**.
- **Cooldown avanzado** estilo WhatsApp (*Todos*, *Mis contactos*, *Mis contactos excepto...*, *Solo seleccionados*, *Nadie*) + tiempos personalizados por contacto específico.
- **Reglas ampliadas**: *Exacta*, *Palabra clave*, *Empieza con*, *Contiene todas*, *Regex*, *Por defecto*, distinguir mayúsculas, ámbito (*Directos / Grupos*), canal específico, delay simulado, cooldown propio por regla, variables `{nombre}`, `{hora}`, `{mensaje}` y botones para reordenar prioridad (↑ / ↓).
- **Personalización de IA estructurada**: contexto sobre ti (0/500), selector de estilo 2×2 (*Por defecto*, *Conciso*, *Socrático*, *Formal*), instrucciones de voz (0/4000) e historial de conversación opcional.
- Modelo por defecto actualizado a **`gemini-3.5-flash-lite`**.
- Incluye `.github/workflows/build-apk.yml` listo para compilar en GitHub Actions.
