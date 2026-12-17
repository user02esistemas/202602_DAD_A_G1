# MovilBus — Sistema Integral de Venta de Pasajes, Encomiendas y Administración

![MovilBus — Portada](MovilBusWebCliente/web/imgs/PanelFrontal.jpg)

**MovilBus** es una solución empresarial distribuida orientada a empresas de transporte interprovincial de pasajeros y carga ligera. El sistema digitaliza y unifica en tiempo real tanto la operación en ventanilla como la gestión administrativa y la atención al público en línea, asegurando que cada pasaje emitido o encomienda registrada desde la web o desde un dispositivo móvil quede sincronizada de manera inmediata sobre una única fuente de datos.

**Universidad Señor de Sipán — Curso: Desarrollo de Aplicaciones**

| Integrante | Responsabilidad |
| :--- | :--- |
| Puicon Perleche Mislena Katherine | Base de datos (`bd/MovilBusDB.sql`) y contratos remotos (`MovilBusInterface`). |
| Risco Rodriguez Franklin Armando | Servidor RMI, control de concurrencia, pruebas de integración y despliegue. |
| Ortiz Santisteban Brando Nahum | Portal web (JSP/Servlets), puente JSON (`/api/*`), `AuthFilter` y token HMAC. |
| Pizarro Echeandia Arni Enoc | Aplicación Android (`MovilBusClienteMovil`), URL del puente, vistas por rol y APK compilado. |

**Docente:** Mg. Vidaurre Flores Miguel Ángel

## 1. Contexto y Alcance Funcional

En el transporte interprovincial tradicional, la venta simultánea de asientos desde distintos puntos de atención suele provocar duplicidad de reservas, desfase en la disponibilidad de unidades y falta de trazabilidad en el cierre de caja. **MovilBus** resuelve esta problemática mediante una arquitectura multicapa construida íntegramente sobre el ecosistema **Java** (RMI, Jakarta EE y Android nativo):

* **Portal Público para Pasajeros (Web):** Permite consultar horarios y rutas disponibles, registrar cuentas de usuario (`CLIENTE_WEB`), comprar pasajes seleccionando ubicación de asiento en el bus y agendar citas para el envío de encomiendas.
* **Panel Administrativo Web (`ADMINISTRADOR` y `VENDEDOR`):** Centraliza el mantenimiento operativo de flota (buses y generación automática de asientos por piso y servicio), conductores, ciudades, rutas comerciales y programación de viajes con tripulación asignada, además de la emisión y anulación de pasajes, gestión de encomiendas y reportes diarios.
* **Aplicación Móvil Administrativa (`MovilBusClienteMovil`):** Herramienta interna nativa en Android diseñada para el personal de agencia y terminal. Replica los módulos operativos y comerciales del panel web según el rol del usuario autenticado, consumiendo los mismos servicios remotos a través de un puente JSON integrado en el servidor web.

### Control de Acceso y Roles

El sistema aplica control de acceso basado en roles tanto en el filtro web (`AuthFilter` con lista blanca) como en los endpoints de la API móvil:

| Rol | Alcance en Web | Alcance en App Android |
| :--- | :--- | :--- |
| **`ADMINISTRADOR`** | Acceso total: mantenimiento de buses, conductores, ciudades, rutas, viajes, ventas, historial, encomiendas, citas y reportes. | Acceso completo a todos los módulos operativos y comerciales del panel. |
| **`VENDEDOR`** | Operación comercial: venta de pasajes, historial y anulaciones, registro/seguimiento de encomiendas, citas y reportes del día. | Acceso exclusivo a *Vender Pasaje*, *Historial de Ventas*, *Encomiendas* y *Reportes del día*. |
| **`CLIENTE_WEB`** | Portada pública, consulta de viajes, compra de pasajes en línea y agendamiento de citas de encomienda. | Sin acceso (bloqueado por validación de rol en la API). |

### Galería de Servicios y Destinos

**Servicios a bordo:**

| Ejecutivo VIP | Presidencial | Premier |
| :---: | :---: | :---: |
| <img src="MovilBusWebCliente/web/imgs/EjecutivoVip.jpg" width="260" alt="Ejecutivo VIP"> | <img src="MovilBusWebCliente/web/imgs/Presidencial.jpg" width="260" alt="Presidencial"> | <img src="MovilBusWebCliente/web/imgs/Premier.jpg" width="260" alt="Premier"> |

**Destinos destacados:**

| Chiclayo | Lima | Trujillo | Piura |
| :---: | :---: | :---: | :---: |
| <img src="MovilBusWebCliente/web/imgs/Chiclayo.jpg" width="200" alt="Chiclayo"> | <img src="MovilBusWebCliente/web/imgs/Lima.jpg" width="200" alt="Lima"> | <img src="MovilBusWebCliente/web/imgs/Trujillo.jpg" width="200" alt="Trujillo"> | <img src="MovilBusWebCliente/web/imgs/Piura.jpg" width="200" alt="Piura"> |

## 2. Arquitectura Técnica

El cliente web y la aplicación Android **nunca se conectan directamente a SQL Server**. Toda la lógica de negocio, validaciones de integridad, cálculo de tarifas y control de concurrencia reside en el servidor **Java RMI** (puerto `3239`), el cual actúa como único intermediario frente a la base de datos `MovilBusDB`.

```
  [ App Android (MovilBusClienteMovil) ]
                 |  HTTP + JSON (Bearer Token HMAC-SHA256)
                 v
  [ MovilBusWebCliente — Tomcat 11 :8080 ]  <-- Navegador Web (JSP / Servlets)
                 |  Java RMI (:3239)
                 v
  [ MovilBusServidor — DAOs Remotos ]       --JDBC (:1433)-->  [ SQL Server (MovilBusDB) ]
                 ^
                 |
       [ MovilBusInterface.jar ]
  (10 DTOs Serializable + 10 Interfaces Remotas)
```

### Decisiones Clave de Diseño

* **Concurrencia y Bloqueo de Asientos (`SERIALIZABLE`):** Al emitir un pasaje desde web o móvil, `VentaDAO` calcula la tarifa final en el servidor (tarifa base de ruta + tipo de asiento + recargo por ubicación), bloquea el asiento mediante `UPDLOCK`/`HOLDLOCK` y registra el pasaje junto con el pago dentro de una única transacción `SERIALIZABLE`. Si un pasaje previo fue anulado, el sistema reutiliza el registro de `Pasaje` respetando la restricción `UNIQUE (id_viaje, id_bus_asiento)`.
* **Conexiones JDBC Independientes:** Cada invocación remota en `MovilBusServidor` abre y cierra su propia conexión contra SQL Server (`ConexionBD`), evitando cuellos de botella o caídas del servidor ante errores puntuales de red.
* **Puente HTTP/JSON para Android (`/api/*`):** Dado que Android no incluye `java.rmi` de forma nativa, `MovilBusWebCliente` incorpora `ApiServlet`, un adaptador REST ligero que traduce las peticiones JSON a llamadas sobre los controles RMI (`control.*`) y gestiona sesiones mediante tokens firmados con **HMAC-SHA256** (12 horas de vigencia).
* **Recursos Visuales:** Las imágenes de portada, servicios y destinos viven en `MovilBusWebCliente/web/imgs/` y se usan como fondos de las tarjetas y del hero del portal público y en la galería de este documento.

### Estructura del Repositorio

| Carpeta / Módulo | Descripción | Artefacto / Tecnología |
| :--- | :--- | :--- |
| `MovilBusInterface/` | 10 DTOs `Serializable` (`Ciudad`, `Bus`, `Conductor`, `Ruta`, `Usuario`, `Viaje`, `Venta`, `Encomienda`, `CitaEncomienda`, `Cliente`) y sus 10 interfaces remotas. | `dist/MovilBusInterface.jar` (Java 21) |
| `MovilBusServidor/` | Implementación de los DAOs remotos (`UnicastRemoteObject`), reglas transaccionales y publicación en registro RMI (`ServidorSistema`). | Java 21 / `mssql-jdbc` |
| `MovilBusWebCliente/` | Controles proxy RMI (`control.*`), Servlets, vistas JSP, filtro `AuthFilter` y puente REST `ApiServlet` (`/api/*`). | WAR para Tomcat 11 |
| `MovilBusWebCliente/web/imgs/` | Imágenes JPG de portada (`PanelFrontal`), servicios (`EjecutivoVip`, `Presidencial`, `Premier`) y destinos (`Chiclayo`, `Lima`, `Trujillo`, `Piura`). | Recursos estáticos del portal |
| `MovilBusClienteMovil/` | Aplicación móvil nativa Android (sin almacenamiento local; sincronización 100% en línea contra el puente `/api/*`). | Android SDK 35 / Java / Material Design |
| `bd/MovilBusDB.sql` | Script DDL/DML con creación de tablas, claves foráneas, restricciones únicas y datos semilla iniciales. | Microsoft SQL Server |

## 3. Requisitos del Entorno

* **JDK 21** (Temurin 21 recomendado; necesario tanto para compilar los módulos Java con `--release 21` como para ejecutar Gradle en Android).
* **Microsoft SQL Server 2019 o superior** con protocolo **TCP/IP** habilitado en el puerto `1433` y modo de autenticación mixta (SQL Server y Windows) activo.
* **Apache Tomcat 10.1 o 11** (compatible con Jakarta EE 10 / `jakarta.servlet`).
* **Android Studio** (AGP 8.x) o Android SDK + JDK 21 para compilar e instalar el APK.

## 4. Guía de Despliegue Rápido

### Paso 1: Base de datos (`SQL Server`)

1. Verificar en *SQL Server Configuration Manager* que el protocolo **TCP/IP** esté habilitado en el puerto `1433`.
2. Ejecutar el script de creación e inicialización con codificación UTF-8 (`-f 65001`) para conservar tildes y caracteres especiales:

```bash
sqlcmd -S localhost\\SQLEXPRESS -U sa -P TU_CLAVE -i bd/MovilBusDB.sql -f 65001
```

> **Credenciales semilla:** `admin / 123456` (`ADMINISTRADOR`) y `vendedor1 / 123456` (`VENDEDOR`).

### Paso 2: Configurar y compilar (`MovilBusRMI`)

1. Copiar `MovilBusServidor/src/config/database.properties.example` como `database.properties` y completar los datos de conexión a SQL Server (o definir las variables de entorno `MOVILBUS_DB_SERVER`, `MOVILBUS_DB_NAME`, `MOVILBUS_DB_USER` y `MOVILBUS_DB_PASSWORD`).
2. Compilar los tres módulos (`MovilBusInterface`, `MovilBusServidor` y `MovilBusWebCliente`):

```bash
cd MovilBusRMI

# Windows CMD:
set CATALINA_HOME=C:\\tomcat11
construir.bat

# Linux / Git Bash:
export CATALINA_HOME=/opt/tomcat11
./build.sh
```

### Paso 3: Arrancar Servidor RMI y Tomcat

1. Iniciar el servidor RMI en el puerto `3239`:

```bash
# Windows CMD:
set MOVILBUS_RMI_HOSTNAME=127.0.0.1
iniciar-servidor.bat

# Linux / Git Bash:
export MOVILBUS_RMI_HOSTNAME=127.0.0.1
./iniciar-servidor.sh
```

2. Copiar `MovilBusRMI/build/MovilBusRMI.war` dentro de `$CATALINA_HOME/webapps/` e iniciar Tomcat (`puerto 8080`). *(Opcionalmente definir `MOVILBUS_API_SECRET` en `setenv.bat` / `setenv.sh` para persistir la firma de tokens entre reinicios).*
3. Comprobar el despliegue:
   * **Portal Web:** `http://localhost:8080/MovilBusRMI/`
   * **Salud del puente API:** `http://localhost:8080/MovilBusRMI/api/health`

### Paso 4: App Android (`MovilBusClienteMovil`)

El APK ya compilado se incluye en el repositorio en `MovilBusClienteMovil/apk/app-movilbus.apk`. Para instalarlo en un emulador o dispositivo conectado por USB:

```bash
cd MovilBusClienteMovil
adb install -r apk/app-movilbus.apk
```

También se puede compilar desde cero con Gradle:

```bash
cd MovilBusClienteMovil
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

* **En emulador Android:** dejar la URL base por defecto `http://10.0.2.2:8080/MovilBusRMI/api/`.
* **En teléfono físico (misma red WiFi):** abrir el puerto `8080` en el firewall de la PC e ingresar `http://<IP_DE_LA_PC>:8080/MovilBusRMI/api/` en la pantalla de inicio de sesión.

## 5. Verificación y Pruebas Automatizadas

El proyecto incluye tres suites de verificación contra SQL Server y Tomcat en ejecución (al finalizar cada prueba, los registros temporales generados se eliminan automáticamente):

```bash
cd MovilBusRMI

# Compilar las suites Java (en Linux/macOS reemplazar ';' por ':')
javac --release 21 -encoding UTF-8 \\
  -cp "build/MovilBusInterface.jar;build/server;lib/mssql-jdbc-13.4.0.jre11.jar" \\
  -d build/tests tests/TestIntegracionRMI.java tests/TestConcurrenciaRMI.java

# 1. Prueba de integración RMI contra SQL Server (34 verificaciones)
java -cp "build/MovilBusInterface.jar;build/server;build/tests;lib/mssql-jdbc-13.4.0.jre11.jar" TestIntegracionRMI

# 2. Prueba de concurrencia: 12 ventas simultáneas sobre el mismo asiento (4 verificaciones)
java -cp "build/MovilBusInterface.jar;build/server;build/tests;lib/mssql-jdbc-13.4.0.jre11.jar" TestConcurrenciaRMI

# 3. Prueba HTTP de extremo a extremo sobre el WAR en Tomcat (20 verificaciones)
./tests/test_web.sh http://127.0.0.1:8080/MovilBusRMI
```
