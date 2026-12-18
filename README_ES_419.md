# Voleicito 🏐

**Voleicito** es una aplicación Android desarrollada con **Jetpack Compose** y **Room Database** para gestionar partidos recreativos de vóley, automatizar el sorteo de equipos, seguir el rendimiento de los jugadores (ranking Elo) y garantizar una rotación justa.

## ✨ Funcionalidades

### 🎮 Gestión de Partidos
- **Sorteo Automático Inteligente**: La app selecciona a las personas y equilibra los equipos de la forma más justa posible, mezclando niveles de habilidad (usando Elo) y distribuyendo de forma uniforme a los jugadores prioritarios.
- **Rotación Justa**: Sistema de cola inteligente para asegurar que todos jueguen.
  - **Prioridad por Partidos**: Al decidir quién entra a la cancha o quién se mantiene para jugar más, **la app prioriza a quien jugó menos veces**.
  - **Manejo de Racha por Modo**: Al alcanzar el límite de victorias, la app aplica el modo elegido: en **Rebalanceo**, divide al equipo ganador; en **Descanso**, puede sacar a los ganadores para dar turno a la cola ("Rey de la Cancha").
- **Armado Manual**: Pantalla dedicada para seleccionar o ajustar manualmente la composición de los equipos.
- **Marcador en Tiempo Real**: Conteo de puntos durante el partido.
- **Partidos por Sets**: Los grupos rotativos pueden jugar partidos únicos o al mejor de 3/mejor de 5, set por set.
- **Equipo con Uno Menos**: Opcionalmente, empieza o sigue el juego con un equipo con un jugador menos cuando no hay suficientes personas.

### 📊 Ranking y Estadísticas
- **Sistema Elo**: Puntaje dinámico calculado después de cada partido según la fuerza del rival (K=32, Elo inicial 1200).
- **Historial de Partidos**: Registro completo de juegos con equipos, marcador final, variación de Elo y promedios por equipo.
- **Compartir**: Exporta el historial como imagen para compartir en redes sociales.
- **Evolución del Elo (Premium)**: Gráfico del Elo de cada jugador a lo largo del tiempo, con vista reciente o completa; los historiales largos se agrupan por día, semana o mes.

### 👥 Gestión de Jugadores y Grupos
- **Múltiples Grupos**: Crea y administra grupos independientes (por ejemplo, "Vóley del Martes", "Vóley de Playa"), cada uno con sus propios jugadores, historial y configuraciones.
- **Tipos de Grupo**: **Recreativo** (balanceo genérico por prioridad) o **Posiciones Fijas** (define la posición preferida/secundaria de cada jugador — Armador, Punta, Central, Opuesto, Líbero — con un motor automático de composición que completa las posiciones necesarias y avisa cuando la composición de un equipo queda incompleta), además de los tipos de torneo de abajo.
- **Perfil de Jugador**: Nombre, Elo y marca de prioridad (o posición, en grupos de Posiciones Fijas).
- **Jugador Prioritario (`isPriority`)**: Marca genérica de equilibrio que puede representar armadores, equilibrio de género o cualquier criterio definido por el grupo.
- **Peaje por Llegada Tardía**: Quienes llegan tarde reciben partidos virtuales extra para compensar, calculados según el promedio de partidos ya jugados.
- **Copia y Restauración**: Exportación/importación de datos completos (JSON) o tablas específicas (CSV).

### 🏆 Torneos
- **Torneo Recreativo y Profesional**: Equipos con nombre (de 2 a 14 jugadores); el profesional también usa las posiciones registradas.
- **Formatos**: Llave eliminatoria (con pases libres y partido por el 3.er lugar opcional), todos contra todos (ida o ida y vuelta) o fase de grupos seguida de eliminatoria; en un solo día o en formato de liga.
- **Asistente de Configuración**: Formato, reglas (al mejor de 1/3/5, puntos por set), participantes, sorteo de equipos equilibrado por Elo con cabezas de equipo opcionales y vista previa antes de empezar.
- **Panel**: Partidos, llave y clasificación (puntuación FIVB 3/2/1/0), con marcador set por set; cada partido terminado cuenta para el historial y el Elo.
- **Imagen del Campeón**: Comparte al campeón como imagen.

### 🎨 Personalización
- **Tema**: Claro, Oscuro o Sistema.
- **Visualización opcional**: Activa o desactiva Elo y peaje en la interfaz.

### ☁️ Inicio de Sesión, Sincronización Premium en la Nube y Transmisión en Vivo para Espectadores
- **Inicio de Sesión Opcional**: Correo/contraseña o inicio de sesión con Google (mediante **Firebase Authentication**); los espectadores también pueden unirse a un grupo de forma anónima con un código de invitación, sin necesidad de cuenta.
- **Planes Premium**: Suscripción mensual o anual (sincronización en la nube de 1 o hasta 5 grupos, con prueba gratis cuando Google Play la ofrece) o la compra única **Apoyador vitalicio** (sincronización de 1 grupo), todo mediante **Google Play Billing**.
- **Sincronización Premium en la Nube**: Permite que el organizador sincronice jugadores, marcador en vivo, historial de partidos y registros de Elo del grupo entre dispositivos, usando **Firebase/Firestore**.
- **Plan Gratuito**: Hasta 3 grupos Recreativo/Posiciones Fijas y 1 torneo en curso. Si Premium termina, hay 14 días para renovar; después, los grupos extra quedan en solo lectura (el historial y la copia de seguridad siguen disponibles) y no se borra nada.
- **Transmisión en Vivo para Espectadores**: Los organizadores pueden generar un código de invitación/acceso permanente para que los espectadores sigan el marcador en tiempo real y, opcionalmente, el historial de partidos y el Elo de los jugadores, sin necesitar una cuenta completa.
- **Personalización de Colores de Equipo**: Los usuarios Premium pueden personalizar los colores de cada equipo (y el color de cada equipo del torneo), solo para sí mismos o (como organizador del grupo) para todos los que visualicen un grupo sincronizado.
- **Eliminación Alineada con LGPD/GDPR**: Eliminar un grupo sincronizado o su cuenta también elimina los datos correspondientes en la nube (jugadores, marcador en vivo, historial, registros de Elo, códigos de invitación) de nuestros servidores.

## 🛠 Tecnologías Utilizadas
- **Lenguaje**: Kotlin
- **Interfaz (UI)**: Compose Multiplatform (Material Design 3), compartida entre Android e iOS (módulo `:shared`)
- **Arquitectura**: MVVM — toda la lógica de negocio en `VoleiViewModel`; DI manual vía `ViewModelFactory`, sin Hilt/Dagger
- **Navegación**: Enum personalizado (`Screen.GAME`, `HISTORY`, `FAQ`, `ABOUT`) con `AnimatedContent`
- **Base de Datos Local**: Room (SQLite) con migraciones incrementales
- **Nube/Backend**: Firebase Authentication (inicio de sesión), Firestore (sincronización en la nube/datos de transmisión en vivo), Cloud Functions, Google Play Billing (suscripciones y compras únicas)
- **Asincronismo**: Coroutines & Flow (`viewModelScope`, `Dispatchers.IO`)
- **Serialización JSON**: kotlinx-serialization
- **Procesamiento de Anotaciones**: KSP (Kotlin Symbol Processing)

## 🚀 Cómo Ejecutar el Proyecto
1. Clona el repositorio:
   ```bash
   git clone https://github.com/bismarckbruno/volei_manager_android.git
   ```
2. Abre el proyecto en **Android Studio**.
3. Sincroniza Gradle y ejecuta la app en un emulador o dispositivo físico (Android 7.0+ / API 24+).
4. Niveles de SDK actuales para publicación en Play Store: **compileSdk 37** y **targetSdk 36** (Android 16).
5. **iOS (en progreso, primera versión solo sin conexión)**: el proyecto Xcode se genera con [XcodeGen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen && cd iosApp && xcodegen generate`) y requiere macOS + Xcode. La sincronización en la nube, el inicio de sesión y las suscripciones aún no están disponibles en iOS. El CI compila en `.github/workflows/ios.yml`.

## ⚙️ Reglas Configurables por Grupo
- **Tamaño del Equipo**: De 2 a 7 jugadores por lado (7 = 6 en cancha + 1 en rotación/líbero); de 2 a 14 en los torneos.
- **Límite de Victorias**: Máximo de victorias consecutivas antes de aplicar la regla del modo activo (dividir en Rebalanceo o rotar descanso en modo Descanso).
- **Prioridad Activada**: Garantiza al menos un jugador prioritario por equipo en el sorteo automático (si hay disponibilidad).

## 🔒 Privacidad, Telemetría y Sincronización Premium
Este proyecto se distribuye bajo la **GNU General Public License v3.0 (GPL-3.0)**. La app principal mantiene los datos de forma local en el dispositivo y, por defecto, no hay ninguna telemetría anónima activa.

Existe una función opcional de telemetría anónima, pero solo con consentimiento explícito del usuario y un flujo de opt-in claro. Cuando se habilita, la recolección se limita a diagnósticos agregados sobre uso y salud de la app, sin incluir nombres, grupos, historial de partidos, identificadores personales ni información sensible. El usuario puede revocar el consentimiento en cualquier momento desde la configuración del app, y la recolección se detiene cuando se retira el consentimiento.

La app también ofrece una capa premium opcional con sincronización en la nube de los datos del grupo (jugadores, marcador en vivo, historial de partidos, registros de Elo), transmisión en vivo para espectadores mediante código de invitación y personalización de colores de equipo, usando **Firebase/Firestore**, **Firebase Authentication** y **Google Play Billing** para suscripciones y compras únicas. El acceso a estas funciones requiere iniciar sesión (o, para espectadores, unirse de forma anónima con un código) y, para las funciones premium, una suscripción activa o la compra vitalicia. Eliminar un grupo sincronizado o la cuenta también borra los datos correspondientes en la nube, en línea con las expectativas de eliminación de datos de la LGPD/GDPR.

## 🎯 Sobre el Proyecto

**Voleicito** es una app Android para organizadores de vóley amateur. Automatiza el balanceo de equipos (con Elo y prioridad), gestiona la fila de espera de forma justa y reduce conflictos en la cancha.

📖 **Documentación de Producto:**
- [Visión de Producto y Personas](docs/product/PERSONAS_ES_419.md)
- [Reglas de Negocio y Algoritmos](docs/product/RULES_ES_419.md)
- [Escenarios Clave de Uso](docs/product/SCENARIOS_ES_419.md)

## 🤝 Contribución y Feedback
¡Las contribuciones son bienvenidas! Siéntete libre de abrir un *pull request*.

¿Encontraste un problema o tienes una idea? Abre un [Issue aquí](https://github.com/bismarckbruno/volei_manager_android/issues/new/choose).

## ⚖️ Documentación Legal
- [Política de Privacidad (ES-419)](https://bismarckbruno.github.io/volei_manager_android/PRIVACY_POLICY_ES_419)
- [Términos de Uso (ES-419)](https://bismarckbruno.github.io/volei_manager_android/TERMS_OF_USE_ES_419)
- [Privacy Policy (EN-US)](https://bismarckbruno.github.io/volei_manager_android/PRIVACY_POLICY)
- [Terms of Use (EN-US)](https://bismarckbruno.github.io/volei_manager_android/TERMS_OF_USE)
- [Política de Privacidade (PT-BR)](https://bismarckbruno.github.io/volei_manager_android/PRIVACY_POLICY_PT_BR)
- [Termos de Uso (PT-BR)](https://bismarckbruno.github.io/volei_manager_android/TERMS_OF_USE_PT_BR)
- [Licencia GPL v3.0](LICENSE)

## ☕ Apoya el Proyecto

**Voleicito** es un proyecto independiente y gratuito. Si la app te ayudó a organizar mejor tus partidos y quieres apoyar nuevas funcionalidades, puedes invitarme un café.

### Formas de apoyar:

* **GitHub Sponsors:** [Apoyar vía GitHub](https://github.com/sponsors/bismarckbruno)
* **PIX:** Opciones abajo:

<details>
  <summary><b>Haz clic para ver el código QR y la clave PIX</b></summary>
  <br>
  <div align="center">
    <img src="apoio/qr_code_pix.png" width="200" alt="Código QR PIX"><br>
    <sub>Escanea el código QR de arriba o usa el código de copia y pega de abajo:</sub>
    <br><br>
    <p><code>00020126650014br.gov.bcb.pix0136d143999e-2f7a-4ce4-84c3-b3b03b41536e0203Pix5204000053039865802BR5925BRUNO_BISMARCK_DA_SILVA_M6006CAXIAS62210517ApoioVoleiManager63044F13</code></p>
  </div>
</details>

---
*¡Cualquier aporte ayuda a mantener el café (y el código) fluyendo!* 🏐
