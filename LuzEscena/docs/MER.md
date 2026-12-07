# MER normalizado · LuzEscena

![MER de LuzEscena](MER_LuzEscena.png)


## Diagrama (Mermaid, se ve directamente en GitHub)

```mermaid
erDiagram
    ORGANIZADOR ||--o{ RESERVA_ILUMINACION : "tiene"
    RESERVA_ILUMINACION ||--o| FOCO_LED : "es un"
    RESERVA_ILUMINACION ||--o| PROYECTOR : "es un"

    ORGANIZADOR {
        varchar codigo PK "ENT-0001"
        varchar nombre
        varchar correo
    }
    RESERVA_ILUMINACION {
        varchar codigo PK "LUZ-0001"
        varchar descripcion
        int cantidad_jornadas
        varchar estado
        varchar tipo
        varchar codigo_organizador FK
    }
    FOCO_LED {
        varchar codigo PK, FK
        int potencia_watts
        varchar montaje
    }
    PROYECTOR {
        varchar codigo PK, FK
        varchar resolucion
        varchar soporte
    }
```

## Decisiones de diseño


- `reserva_iluminacion` guarda lo común: código, descripción, jornadas, estado, organizador y la columna
  `tipo` que indica qué subtipo es.
- `foco_led` y `proyector` guardan solo los atributos propios, y su clave primaria es a la vez clave foránea
  hacia la solicitud (relación 1 a 0..1). Con `ON DELETE CASCADE`, borrar la solicitud borra su detalle.

Así no hay columnas vacías (NULL) por tipo y cada restricción de rango (potencia 1–500, opciones de montaje,
resolución y soporte) vive en la tabla del subtipo al que pertenece.

**Relación 1:N.** Un `organizador` puede tener cero o muchas solicitudes; cada solicitud pertenece a exactamente
un organizador (`codigo_organizador` es `NOT NULL` y tiene clave foránea).

## Verificación de la normalización

| Forma normal | Cumplimiento |
| --- | --- |
| 1FN | Todos los atributos son atómicos; no hay grupos repetidos. Cada tabla tiene clave primaria. |
| 2FN | Todas las claves primarias son simples (un solo campo), así que no hay dependencias parciales. |
| 3FN | Ningún atributo no clave depende de otro atributo no clave. Los datos del organizador (nombre, correo) están en su propia tabla y no se repiten en cada solicitud. |

**El valor calculado no se almacena.** `calcularValor()` deriva el valor desde jornadas, potencia, montaje,
resolución y soporte. Guardarlo duplicaría información derivada y podría quedar desactualizado.

## Restricciones de la base de datos

| Tabla | Restricciones |
| --- | --- |
| `organizador` | PK `codigo`; formato `ENT-dddd`; nombre no vacío; correo con formato válido. |
| `reserva_iluminacion` | PK `codigo`; formato `LUZ-dddd`; jornadas entre 1 y 100; estado y tipo con valores permitidos; FK a `organizador`. |
| `foco_led` | PK y FK `codigo`; potencia entre 1 y 500; montaje `BASICO` o `REFORZADO`. |
| `proyector` | PK y FK `codigo`; resolución `HD` o `FULL_HD`; soporte `MESA` o `TRIPODE`. |

La unicidad del código `LUZ-` entre ambos tipos queda garantizada porque ambos subtipos comparten la misma
tabla padre y la misma clave primaria.
