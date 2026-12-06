# Sistema de Reserva de Canchas Deportivas

Aplicación web desarrollada en **Java 21**, **Spring Boot 3.3.5** y **PostgreSQL** para gestionar el alquiler de instalaciones deportivas institucionales, validar disponibilidad de horarios, repartir tarifas en cuotas iguales entre los participantes y controlar el registro de pagos hasta la confirmación automática de la reserva.

## Tecnologías Utilizadas

- **Backend:** Java 21, Spring Boot 3.3.5 (Spring Web, Spring JDBC, Thymeleaf)
- **Base de datos:** PostgreSQL (esquema, restricciones y disparadores en `sql/bd_alquiler_canchas.sql`)
- **Frontend:** HTML5, CSS3 y plantillas Thymeleaf
- **Gestión de dependencias:** Maven

## Estructura del Proyecto

```text
reservas-canchas/
├── sql/
│   └── bd_alquiler_canchas.sql          # Script de creación de tablas, datos iniciales y triggers
├── src/main/java/com/canchas/
│   ├── controller/
│   │   └── ReservaController.java       # Rutas web, sesión y flujo de reservas/pagos
│   ├── model/
│   │   ├── Cancha.java
│   │   ├── ParticipanteCuota.java
│   │   ├── Reserva.java
│   │   ├── TipoCancha.java
│   │   └── Usuario.java
│   ├── repository/
│   │   └── ReservaRepository.java       # Consultas SQL con JdbcTemplate
│   ├── service/
│   │   └── ReservaService.java          # Validaciones de negocio, cálculo de tarifas y cuotas
│   └── ReservasApplication.java         # Clase principal de arranque
└── src/main/resources/
    ├── templates/
    │   ├── login.html                   # Inicio de sesión institucional
    │   ├── panel.html                   # Registro de reserva, tarifas y listado
    │   └── detalle.html                 # Control de recaudación y pago individual de cuotas
    └── application.properties           # Configuración de puerto (8081) y conexión a PostgreSQL
```

## Funcionalidades Principales

1. **Autenticación institucional:** Validación de usuarios activos (alumnos matriculados y docentes).
2. **Validación de disponibilidad y aforo:** Verificación de cruces de horario por cancha y control de participantes mínimos y máximos según el deporte (`FUTBOL`, `BASQUET`, `FRONTON`, `VOLEY`, `PING_PONG`).
3. **Cálculo automático de tarifas y cuotas:** Cálculo del monto total según la tarifa por hora registrada en base de datos y división equitativa entre todos los participantes (incluido el organizador).
4. **Control de pagos y confirmación automática:** Registro individual de pagos con medio de pago y número de operación; al completarse el 100 % de las cuotas, la reserva cambia automáticamente de `PENDIENTE` a `CONFIRMADA`.

## Instalación y Ejecución

1. **Preparar la base de datos:**
   - Crea una base de datos llamada `bd_alquiler_canchas` en PostgreSQL.
   - Ejecuta el script ubicado en `sql/bd_alquiler_canchas.sql`.
2. **Configurar credenciales:**
   - Ajusta `spring.datasource.username` y `spring.datasource.password` en `src/main/resources/application.properties` según tu instalación local de PostgreSQL.
3. **Ejecutar la aplicación:**
   - Inicia `ReservasApplication.java` desde tu IDE o ejecuta `mvn spring-boot:run` en la raíz del proyecto.
   - Abre en el navegador: `http://localhost:8081`

## Usuarios de Prueba

| Rol / Estado | Correo institucional | Contraseña |
| :--- | :--- | :--- |
| Alumna activa | `lucia.ramos@institucion.edu.pe` | `123456` |
| Profesor activo | `carlos.mendoza@institucion.edu.pe` | `123456` |
| Alumno sin matrícula vigente | `diego.torres@institucion.edu.pe` | `123456` |