# LuzEscena

Sistema de gestión de servicio de iluminación para eventos. Aplicación de escritorio en **JavaFX** que registra
solicitudes de tipo **FocoLED** y **Proyector**, calcula su valor en pesos chilenos y guarda los datos en **MySQL**.

> **Asignatura:** DSY1102 – Programación Orientada a Objetos · Evaluación Final Transversal (EFT)
> **Integrantes:** Carla Medina · Joaquin Araya

## Tecnologías

| Herramienta | Versión |
| --- | --- |
| Java (JDK) | 21 |
| JavaFX | 21.0.5 |
| Maven | 3.9+ (incluido en IntelliJ IDEA) |
| MySQL Server / Workbench | 8.0.16 o superior |
| Driver JDBC | mysql-connector-j 8.4.0 |
| Pruebas | JUnit 5 |

## Estructura del proyecto

```
LuzEscena/
├── pom.xml                         Dependencias y plugins de Maven
├── sql/luzescena.sql               Script de creación de la base de datos y datos de prueba
├── docs/
│   ├── MER.md                      MER normalizado y justificación del diseño
│   ├── MER_LuzEscena.png           Diagrama del MER
│   ├── mer.dot                     Fuente editable del diagrama
│   └── GUIA_GITHUB.md              Pasos para subir el proyecto a GitHub
└── src/
    ├── main/java/cl/luzescena/
    │   ├── Launcher.java           Punto de entrada para IntelliJ
    │   ├── LuzEscenaApp.java       Clase de inicio (Application): arma las dependencias
    │   ├── model/                  Modelo: ReservaIluminacion (abstracta), FocoLED, Proyector, Organizador,
    │   │                           Resumible (interfaz de negocio) y enumeraciones
    │   ├── controller/             Controladores JavaFX (vista principal y formulario)
    │   ├── dao/                    Interfaces DAO  ·  dao/impl/: implementaciones MySQL (JDBC)
    │   ├── repository/             LuzEscenaRepository: único punto de acceso para los controladores
    │   ├── config/ConexionBD.java  Parámetros y apertura/cierre de conexiones
    │   ├── exception/              Excepciones específicas del negocio y de persistencia
    │   └── util/                   Validador, Formato (pesos), Alertas y Vistas (CSS)
    ├── main/resources/
    │   ├── fxml/                   principal.fxml · formulario-reserva.fxml (editables en Scene Builder)
    │   ├── css/estilos.css         Hoja de estilos única para todas las vistas
    │   └── db.properties.example   Plantilla de conexión (se copia como db.properties)
    └── test/java/                  Pruebas unitarias del modelo y del Repository
```


## Cumplimiento del caso

### Modelo (C1–C8)

| Requisito | Dónde está |
| --- | --- |
| C1 Clase abstracta, subtipos con dos atributos propios | `ReservaIluminacion`, `FocoLED`, `Proyector` |
| C2 `calcularValor()` redefinido | `FocoLED`, `Proyector` |
| C3 Interfaz de negocio `Resumible.obtenerResumen()` | `Resumible` y ambos subtipos |
| C4 Organizador (ENT-0001), relación 1:N | `Organizador`, FK en `reserva_iluminacion` |
| C5 Código `LUZ-` + 4 dígitos, único e inmutable | `Validador`, atributo `final`, PK en la base |
| C6 Estados Pendiente → En proceso → Finalizada | `EstadoSolicitud` |
| C7 Validaciones y excepciones específicas | `Validador`, `exception/` |
| C8 Datos ficticios, sin servicios externos | `sql/luzescena.sql` |

**Cálculo del valor**

- FocoLED: `jornadas × potencia (W) × tarifa` (básico $50, reforzado $150).
- Proyector: `jornadas × (tarifa por resolución + recargo por soporte)` (HD $2.000, Full HD $3.500, mesa $0, trípode $500).

| Solicitud | Datos | Resultado |
| --- | --- | --- |
| LUZ-0001 | FocoLED, 2 jornadas, 10 W, reforzado | $3.000 |
| LUZ-0002 | Proyector, 3 jornadas, Full HD, trípode | $12.000 |

### Requisitos funcionales (RF1–RF8)

| RF | Descripción | Implementación |
| --- | --- | --- |
| RF1 | Registrar en vista secundaria, organizador existente o nuevo | `formulario-reserva.fxml`, `FormularioReservaController` |
| RF2 | `TableView` con `ObservableList` | `PrincipalController` (código, tipo, organizador, estado, valor) |
| RF3 | Búsqueda en tiempo real por código o nombre del organizador | `FilteredList` + `ReservaIluminacion.coincideCon()` |
| RF4 | Editar con formulario precargado y código bloqueado | `FormularioReservaController.precargar()` |
| RF5 | Eliminar con confirmación | `PrincipalController.onEliminar()` |
| RF6 | Campos propios habilitados según el tipo | `actualizarCamposPorTipo()`; los deshabilitados no se leen |
| RF7 | CSS propio en todas las vistas y diálogos | `estilos.css`, `Vistas`, `Alertas` |
| RF8 | Persistencia solo en MySQL | `dao/impl/*DAOMySQL` |

### Variantes asignadas

- **R1** — Solo se puede avanzar al estado siguiente (botón **Avanzar estado** o lista de estados en el formulario de
  edición, que ofrece solo el actual y el siguiente). Una solicitud **Finalizada** no puede editarse ni eliminarse.
  La regla se aplica en tres niveles: interfaz, `Repository` y modelo (`EstadoSolicitud.puedeAvanzarA`).
- **I2** — Cada estado tiene su propio estilo en las filas de la tabla: amarillo (Pendiente), azul (En proceso) y
  verde atenuado con cursiva (Finalizada). Se aplica con `setRowFactory` y las clases `fila-pendiente`,
  `fila-en-proceso` y `fila-finalizada` del CSS.
