# MapITA: plan de desarrollo (cierre en 2 noches)

## Decisiones tomadas
- **UI:** Jetpack Compose + Material 3. Paquete `com.roblex.mapita`. MVVM: cada pantalla tiene su ViewModel, que expone su `UiState` con `StateFlow`. Sin Hilt: repositorios simples en `data/`.
- **Backend:** Firebase Auth (correo/contraseña + anónimo para visitantes QR) y Cloud Firestore.
- **Roles:** solo dos. `MEMBER` (alumnos y docentes, con el mismo trato) y `VISITOR` (pase QR). **No hay rol de administrador** (se omitió por tiempo). El rol se deduce del método de inicio de sesión (correo = MEMBER, anónimo = VISITOR) y no se guarda en Firestore.
- **Registro institucional:** solo correos que terminan en `@aguascalientes.tecnm.mx`, y el correo debe estar verificado (`sendEmailVerification`). La regla se valida en la app (`util/InstitutionalEmail.kt`) y también en las reglas de Firestore (dominio + `email_verified`).
- **Datos administrativos:** las áreas y los pases QR se crean a mano en la consola de Firebase. Para la app son de solo lectura.
- **Mapa:** imagen del campus con marcadores en coordenadas normalizadas (0–1). Rutas con un grafo de caminos (nodos y aristas) en un JSON local, Dijkstra y trazo con `Canvas`. La información de las áreas y las reseñas vive en Firestore. Si la imagen viene de Google, la atribución debe quedar visible.
- **QR:** un QR = un pase temporal compartido. Cada teléfono entra con Auth anónimo y queda ligado al pase. Cuando el pase vence o se desactiva, todos los visitantes vuelven al Login. Las reglas de Firestore lo validan con la hora del servidor.
- **Visitante:** ve Mapa, Área (con reseñas) y Ruta. No ve Horario ni escribe reseñas. Su Perfil es reducido (tiempo restante y Salir).
- **Idiomas:** español (por defecto), inglés y portugués, con selector dentro de la app.
- **Navegación:** BottomNavigation con Map · Schedule · Profile. Configuración, Contacto y Ayuda se abren desde la barra superior o desde Perfil.
- **Código en inglés:** identificadores, archivos, paquetes, comentarios, colecciones y campos de Firestore, y nombres de recursos. El texto visible va traducido en `strings.xml`.

## Convenciones de nombres
- Paquetes de pantalla: `ui/splash`, `ui/onboarding`, `ui/login`, `ui/register`, `ui/verifyemail`, `ui/resetpassword`, `ui/map`, `ui/area`, `ui/route`, `ui/schedule`, `ui/profile`, `ui/settings`, `ui/contact`, `ui/help`, `ui/legal`.
- Pantallas adicionales: `schedule/ClassDetailScreen` y `schedule/ClassEditScreen` (fase D), `profile/ChangePasswordScreen` (fase E).
- Componentes en `ui/components/`; tema en `ui/theme/`; rutas y constantes en `util/`.
- Firestore:
    - `users/{uid}`: name, email (se crea en el primer inicio de sesión con el correo ya verificado)
    - `qrPasses/{passId}`: name, expiresAt, active (se crea en la consola)
    - `visitors/{uid}`: passId, joinedAt
    - `areas/{areaId}`: name, description, building, x, y, ... (se crea en la consola) y la subcolección `reviews/{reviewId}` (authorUid, rating, text, createdAt)
    - `schedules/{uid}`: las subcolecciones `subjects/{subjectId}` (name, teacher, colorIndex) y `classes/{classId}` (subjectId, days, start, end, room, areaId). `days` es una lista ISO (1 = lunes ... 7 = domingo); `start` y `end` son minutos desde la medianoche.

## Navegación (definida en `main` antes de separar las ramas)
Todas las rutas están en `util/Routes.kt` y todas las pantallas ya están registradas en `ui/MapItaApp.kt` con una pantalla temporal. Cada integrante solo reemplaza el contenido de sus pantallas; no hace falta tocar `MapItaApp.kt` ni `Routes.kt`.

| Fase | Ruta | Argumento |
|---|---|---|
| B | `splash`, `onboarding`, `login`, `register`, `verify_email`, `reset_password` | — |
| Barra inferior | `map`, `schedule`, `profile` | — |
| C | `area/{areaId}` | obligatorio |
| C | `route?areaId={areaId}` | opcional: destino. El punto de partida se elige en la pantalla |
| D | `schedule/class/{classId}` | obligatorio (detalle de clase) |
| D | `schedule/edit?classId={classId}` | opcional: sin él se crea una clase, con él se edita |
| E | `change_password`, `settings`, `contact`, `help` | — |
| E | `legal/{type}` | `terms`, `privacy` o `license` |

- Para navegar se usan las funciones de `Routes` (`Routes.area(id)`, `Routes.route(areaId)`, `Routes.classEdit()`...), nunca cadenas escritas a mano.
- "Cómo llegar" (Área) e "Ir al salón" (Horario) abren la misma ruta: `Routes.route(areaId)`.
- La firma de cada pantalla (argumentos + callbacks de navegación) es el acuerdo entre fases. Si alguien necesita un callback nuevo, tiene que editar `MapItaApp.kt`, así que debe avisar al equipo.
- La app arranca en Splash. Mientras no exista la fase B, el Splash temporal salta directo al Mapa.
- Splash, Login, Verificar correo y Cerrar sesión limpian el historial al navegar (`clearAndNavigate`). La barra inferior regresa a `map` como raíz.
- El escáner QR no tiene ruta: el escáner de Google abre su propia interfaz. El enlace `mapita://pass/{passId}` lo procesa Login.
- Pendiente para la fase B (marcado con `TODO` en `MapItaApp.kt`): ocultar Horario a los visitantes y mandar al Login cuando el pase vence o se cierra sesión.

## Fases
| Fase | Contenido | Rama |
|---|---|---|
| A. Base | Dependencias de Gradle, plugin de google-services, NavHost con todas las rutas, BottomNavBar, pantallas temporales de todas las fases, strings en es/en/pt | `main` (antes de crear ramas) |
| B. Auth y sesión | AuthRepository, PassRepository, ViewModel de sesión, Splash, Login (correo institucional + QR), Registro, Verificar correo, Restablecer contraseña, reglas de Firestore | integrante 1 |
| C. Mapa | Imagen del campus, marcadores, búsqueda y filtros, detalle de Área con CRUD de reseñas, Ruta (grafo + Dijkstra + Canvas) | integrante 2 |
| D. Horario | CRUD de clases, detalle de clase, botón "ir al salón" que abre la Ruta | integrante 3 |
| E. Perfil y extras | Perfil (datos, cambiar contraseña, cerrar sesión), Contacto con Intents, Configuración (tema e idioma), Ayuda/FAQ, Términos, Privacidad, Licencia | integrante 4 |
| F. Cierre | Ícono propio, landscape en 3 pantallas (Map, Area, Schedule), paleta propia (`dynamicColor = false`), estados de carga/vacío/error, build release, merge final | todos |

Orden sugerido: A el primer día, temprano. B a E en paralelo durante la noche 1 y parte de la noche 2. F al final de la noche 2.

## Rúbrica → dónde se cumple
| Criterio | Cobertura |
|---|---|
| Diseño UX / Material Design | Material 3, componentes en `ui/components/`, strings revisados |
| Experiencia visual | Ícono propio, landscape en Map/Area/Schedule, 3 idiomas con selector |
| Navegación | BottomNavigation, acciones en la barra superior, Intents en Contacto |
| Auth y base de datos | Firebase Auth (correo institucional verificado + QR) + Firestore, CRUD de reseñas y de horario, corrutinas (sin bloquear el hilo principal) |
| Estabilidad | UiState con estados de carga, vacío y error; sesión validada en Splash; dependencias de depuración solo en debug |

## Pendiente de definir
- Número de integrantes y asignación de fases.
- Origen de la imagen del campus.
- Acciones de la barra superior: desde qué pantallas (además de Perfil) se abren Configuración, Contacto y Ayuda. Si se abren desde el Mapa, hay que agregar esos callbacks a `MapScreen` antes de separar las ramas.
- Convención de strings: crearlos desde el inicio en un archivo por fase (`strings_<fase>.xml` en `values/`, `values-en/` y `values-pt/`) o usar el prefijo temporal `TR_` en el código y pasarlos a `strings.xml` antes de la fase F. Con `TR_`, el selector de idioma no cambia esos textos hasta que se pasen.
- Si el selector de idioma usa AppCompat (necesario en API 29–32): agregar la dependencia, cambiar `MainActivity` a `AppCompatActivity`, cambiar el padre de `Theme.MapITA` a uno de AppCompat y agregar `autoStoreLocales` y `locale_config.xml` en el Manifest. Conviene hacerlo en `main` antes de separar las ramas.
