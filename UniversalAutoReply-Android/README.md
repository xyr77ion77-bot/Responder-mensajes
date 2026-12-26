# NexoBot v3 (Android + Arquitectura Hexagonal + UI estilo Discord)

## Novedades v3
- **Identidad NexoBot** con tus 3 íconos de nodos integrados:
  - Launcher icon adaptativo (`mipmap-anydpi-v26` + todas las densidades `mdpi` a `xxxhdpi`).
  - Capa `monochrome` para **íconos tematizados en Android 13+**.
  - Selector de tonalidad dentro de la app (*Cian Nexo*, *Blurple*, *Verde*, *Rosa*, *Ámbar*) que tiñe el ícono monocromo y los acentos al instante.
- **Interfaz estilo Discord** (`#1E1F22`, `#2B2D31`, `#313338`) con barra superior `# inicio / # contactos / # reglas / # ia / # registro` y punto de estado en línea.
- **Pantalla de bienvenida** ligera con el logo de NexoBot (solo la primera vez).
- **Pestaña dedicada de Chats / Contactos** rápida (sin lag): carga en segundo plano (`Dispatchers.IO`), lupa de búsqueda filtrada con `remember` y botón **Selec. Todo / Quitar todo**.
