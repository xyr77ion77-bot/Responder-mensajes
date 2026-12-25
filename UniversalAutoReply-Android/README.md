# Universal AutoReply (Android + Arquitectura Hexagonal)

Aplicación ligera para Android (Kotlin + Jetpack Compose) que responde automáticamente mensajes entrantes desde notificaciones (`NotificationListenerService` + `RemoteInput`) con integración opcional a APIs de IA.

## Arquitectura universal (Puertos y Adaptadores)

El núcleo (`core/`) no tiene dependencias de Android ni de SDKs externos. Puedes reutilizarlo en Kotlin Multiplatform, escritorio o servidor JVM cambiando solo los adaptadores.

```
app/src/main/java/com/universal/autoreply/
├── core/
│   ├── model/Models.kt          # Modelos puros (mensajes, reglas, IA, horarios, logs)
│   ├── ports/Ports.kt           # Interfaces MessageChannelAdapter, AIProviderAdapter, StorageAdapter, LoggerPort
│   └── engine/AutoReplyEngine.kt# Motor de reglas, filtros, cooldown, historial y fallback
├── adapters/
│   ├── channel/android/
│   │   └── AutoReplyNotificationListener.kt  # Canal Android (WhatsApp, Telegram, Instagram, etc.)
│   ├── ai/
│   │   ├── HttpHelper.kt                     # Cliente HTTP ligero (HttpURLConnection)
│   │   ├── OpenAICompatibleAdapter.kt        # OpenAI, Groq, OpenRouter, Ollama, DeepSeek
│   │   ├── GeminiAdapter.kt                  # Google Gemini REST API
│   │   ├── AnthropicAdapter.kt               # Anthropic Messages API
│   │   └── AIProviderFactory.kt
│   └── storage/
│       ├── AndroidStorageAdapter.kt          # JSON en SharedPreferences + API Key cifrada (EncryptedSharedPreferences)
│       └── InMemoryLogger.kt
└── ui/
    ├── AppContainer.kt
    ├── MainViewModel.kt
    ├── MainActivity.kt                       # 4 pestañas: Inicio, Reglas, IA, Registro
    └── theme/Theme.kt
```

## Cómo compilar y probar

1. Abre la carpeta `UniversalAutoReply-Android` en **Android Studio** (Koala/Ladybug o superior) con **JDK 17**.
2. Espera a que Gradle sincronice las dependencias (Android Studio generará el wrapper automáticamente si usas "Sync Project").
3. Ejecuta en un dispositivo físico Android 8.0+ (`minSdk = 26`) o emulador.
4. En la pestaña **Inicio**, pulsa **Abrir ajustes** y concede el permiso de **Acceso a notificaciones** a *Universal AutoReply*.
5. Configura tus reglas o activa la pestaña **IA** con tu proveedor y `API Key`, y pulsa **Probar conexión con IA**.

## Cómo añadir un nuevo canal o proveedor de IA

- **Nuevo canal** (ej. Telegram Bot API, WhatsApp Cloud API, Discord): crea una clase que implemente `MessageChannelAdapter` y llama a `engine.processIncoming(mensaje, adaptador)`.
- **Nuevo proveedor de IA**: crea una clase que implemente `AIProviderAdapter` y regístrala en `AIProviderFactory.kt` sin modificar `AutoReplyEngine`.
