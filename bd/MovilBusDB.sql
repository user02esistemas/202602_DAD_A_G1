/* =========================================================================
   MOVILBUS - Script de creacion de la base de datos (SQL Server)
   Proyecto: MovilBusRMI + app Android celular_movilbus
   -------------------------------------------------------------------------
   Uso (Windows, desde CMD):
       sqlcmd -S localhost -U sa -P TU_CLAVE -i MovilBusDB.sql -f 65001

   Con autenticacion de Windows:
       sqlcmd -S localhost -E -i MovilBusDB.sql -f 65001

   El script crea la base MovilBusDB si no existe, todas las tablas con sus
   restricciones y los datos minimos para operar (roles, usuarios, catalogo
   de servicios, tipos de asiento, ciudades, un conductor, dos buses con sus
   asientos y dos rutas).

   Es para una instalacion NUEVA. Si la base ya existe con datos, no lo
   ejecute: las tablas no se recrean (IF OBJECT_ID ... IS NULL) pero los
   INSERT fallarian por las claves primarias.
   ========================================================================= */

SET NOCOUNT ON;
GO

IF DB_ID(N'MovilBusDB') IS NULL
BEGIN
    CREATE DATABASE MovilBusDB;
END
GO

USE MovilBusDB;
GO

/* ------------------------------------------------------------------ Roles */
IF OBJECT_ID(N'dbo.Roles', N'U') IS NULL
CREATE TABLE dbo.Roles (
    id_rol      int IDENTITY(1,1) NOT NULL,
    nombre_rol  varchar(50)       NOT NULL,
    CONSTRAINT PK_Roles PRIMARY KEY (id_rol)
);
GO

/* --------------------------------------------------------------- Servicio */
IF OBJECT_ID(N'dbo.Servicio', N'U') IS NULL
CREATE TABLE dbo.Servicio (
    id_servicio      int IDENTITY(1,1) NOT NULL,
    nombre_servicio  varchar(50)       NOT NULL,
    descripcion      varchar(150)      NULL,
    CONSTRAINT PK_Servicio PRIMARY KEY (id_servicio)
);
GO

/* ------------------------------------------------------------ Tipo_Asiento */
IF OBJECT_ID(N'dbo.Tipo_Asiento', N'U') IS NULL
CREATE TABLE dbo.Tipo_Asiento (
    id_tipo_asiento   int IDENTITY(1,1) NOT NULL,
    descripcion       varchar(50)       NOT NULL,
    precio_adicional  decimal(8,2)      NOT NULL CONSTRAINT DF_Tipo_Asiento_Precio DEFAULT (0.00),
    CONSTRAINT PK_Tipo_Asiento PRIMARY KEY (id_tipo_asiento)
);
GO

/* --------------------------------------------------------------- Usuarios */
IF OBJECT_ID(N'dbo.Usuarios', N'U') IS NULL
CREATE TABLE dbo.Usuarios (
    id_usuario  int IDENTITY(1,1) NOT NULL,
    username    varchar(50)       NOT NULL,
    password    varchar(255)      NOT NULL,
    nombre      varchar(100)      NOT NULL,
    apellido    varchar(100)      NOT NULL,
    estado      varchar(20)       NOT NULL CONSTRAINT DF_Usuarios_Estado DEFAULT ('ACTIVO'),
    id_rol      int               NOT NULL,
    CONSTRAINT PK_Usuarios PRIMARY KEY (id_usuario),
    CONSTRAINT UQ_Usuarios_Username UNIQUE (username),
    CONSTRAINT FK_Usuarios_Roles FOREIGN KEY (id_rol) REFERENCES dbo.Roles (id_rol)
);
GO

/* --------------------------------------------------------------- Ciudades */
IF OBJECT_ID(N'dbo.Ciudades', N'U') IS NULL
CREATE TABLE dbo.Ciudades (
    id_ciudad    int IDENTITY(1,1) NOT NULL,
    nombre       varchar(100)      NOT NULL,
    departamento varchar(100)      NOT NULL,
    estado       varchar(20)       NOT NULL CONSTRAINT DF_Ciudades_Estado DEFAULT ('ACTIVO'),
    CONSTRAINT PK_Ciudades PRIMARY KEY (id_ciudad)
);
GO

/* ------------------------------------------------------------ Conductores */
IF OBJECT_ID(N'dbo.Conductores', N'U') IS NULL
CREATE TABLE dbo.Conductores (
    id_conductor  int IDENTITY(1,1) NOT NULL,
    dni           varchar(8)        NOT NULL,
    nombre        varchar(100)      NOT NULL,
    apellido      varchar(100)      NOT NULL,
    nro_licencia  varchar(30)       NOT NULL,
    estado        varchar(20)       NOT NULL CONSTRAINT DF_Conductores_Estado DEFAULT ('DISPONIBLE'),
    CONSTRAINT PK_Conductores PRIMARY KEY (id_conductor),
    CONSTRAINT UQ_Conductores_Dni UNIQUE (dni)
);
GO

/* -------------------------------------------------------------------- Bus */
IF OBJECT_ID(N'dbo.Bus', N'U') IS NULL
CREATE TABLE dbo.Bus (
    id_bus              int IDENTITY(1,1) NOT NULL,
    placa               varchar(15)       NOT NULL,
    marca               varchar(50)       NOT NULL,
    modelo              varchar(50)       NOT NULL,
    capacidad_asientos  int               NOT NULL,
    cantidad_pisos      int               NOT NULL CONSTRAINT DF_Bus_Pisos DEFAULT (1),
    estado              varchar(20)       NOT NULL CONSTRAINT DF_Bus_Estado DEFAULT ('ACTIVO'),
    id_servicio         int               NOT NULL CONSTRAINT DF_Bus_Servicio DEFAULT (1),
    CONSTRAINT PK_Bus PRIMARY KEY (id_bus),
    CONSTRAINT UQ_Bus_Placa UNIQUE (placa),
    CONSTRAINT FK_Bus_Servicio FOREIGN KEY (id_servicio) REFERENCES dbo.Servicio (id_servicio)
);
GO

/* ----------------------------------------------------------- Bus_Asiento */
IF OBJECT_ID(N'dbo.Bus_Asiento', N'U') IS NULL
CREATE TABLE dbo.Bus_Asiento (
    id_bus_asiento    int IDENTITY(1,1) NOT NULL,
    id_bus            int               NOT NULL,
    numero_asiento    int               NOT NULL,
    piso              int               NOT NULL,
    fila              int               NOT NULL,
    columna           int               NOT NULL,
    posicion          varchar(30)       NOT NULL CONSTRAINT DF_Asiento_Posicion DEFAULT ('VENTANA'),
    estado            varchar(20)       NOT NULL CONSTRAINT DF_Asiento_Estado DEFAULT ('DISPONIBLE'),
    id_tipo_asiento   int               NOT NULL,
    recargo_ubicacion decimal(8,2)      NOT NULL CONSTRAINT DF_Asiento_Recargo DEFAULT (0.00),
    CONSTRAINT PK_Bus_Asiento PRIMARY KEY (id_bus_asiento),
    CONSTRAINT UQ_Bus_Asiento UNIQUE (id_bus, numero_asiento),
    CONSTRAINT FK_Asiento_Bus  FOREIGN KEY (id_bus)          REFERENCES dbo.Bus (id_bus),
    CONSTRAINT FK_Asiento_Tipo FOREIGN KEY (id_tipo_asiento) REFERENCES dbo.Tipo_Asiento (id_tipo_asiento)
);
GO

/* ------------------------------------------------------------------- Ruta */
IF OBJECT_ID(N'dbo.Ruta', N'U') IS NULL
CREATE TABLE dbo.Ruta (
    id_ruta         int IDENTITY(1,1) NOT NULL,
    id_origen       int               NOT NULL,
    id_destino      int               NOT NULL,
    duracion_horas  decimal(4,2)      NOT NULL,
    precio_base     decimal(8,2)      NOT NULL,
    estado          varchar(20)       NOT NULL CONSTRAINT DF_Ruta_Estado DEFAULT ('ACTIVO'),
    CONSTRAINT PK_Ruta PRIMARY KEY (id_ruta),
    CONSTRAINT FK_Ruta_Origen  FOREIGN KEY (id_origen)  REFERENCES dbo.Ciudades (id_ciudad),
    CONSTRAINT FK_Ruta_Destino FOREIGN KEY (id_destino) REFERENCES dbo.Ciudades (id_ciudad)
);
GO

/* ---------------------------------------------------------------- Cliente */
IF OBJECT_ID(N'dbo.Cliente', N'U') IS NULL
CREATE TABLE dbo.Cliente (
    id_cliente      int IDENTITY(1,1) NOT NULL,
    dni             varchar(8)        NOT NULL,
    nombre          varchar(100)      NOT NULL,
    apellido        varchar(100)      NOT NULL,
    telefono        varchar(15)       NULL,
    email           varchar(150)      NULL,
    fecha_registro  date              NOT NULL CONSTRAINT DF_Cliente_Fecha DEFAULT (GETDATE()),
    id_usuario      int               NULL,
    CONSTRAINT PK_Cliente PRIMARY KEY (id_cliente),
    CONSTRAINT UQ_Cliente_Dni UNIQUE (dni),
    CONSTRAINT FK_Cliente_Usuarios FOREIGN KEY (id_usuario) REFERENCES dbo.Usuarios (id_usuario)
);
GO

/* ------------------------------------------------------------------ Viaje */
IF OBJECT_ID(N'dbo.Viaje', N'U') IS NULL
CREATE TABLE dbo.Viaje (
    id_viaje                     int IDENTITY(1,1) NOT NULL,
    fecha_hora_salida            datetime2         NOT NULL,
    estado                       varchar(20)       NOT NULL CONSTRAINT DF_Viaje_Estado DEFAULT ('PROGRAMADO'),
    id_bus                       int               NOT NULL,
    id_ruta                      int               NOT NULL,
    fecha_hora_llegada_estimada  datetime2         NULL,
    CONSTRAINT PK_Viaje PRIMARY KEY (id_viaje),
    CONSTRAINT FK_Viaje_Bus  FOREIGN KEY (id_bus)  REFERENCES dbo.Bus (id_bus),
    CONSTRAINT FK_Viaje_Ruta FOREIGN KEY (id_ruta) REFERENCES dbo.Ruta (id_ruta)
);
GO

/* -------------------------------------------------------- Viaje_Conductor */
IF OBJECT_ID(N'dbo.Viaje_Conductor', N'U') IS NULL
CREATE TABLE dbo.Viaje_Conductor (
    id_viaje_conductor  int IDENTITY(1,1) NOT NULL,
    id_viaje            int               NOT NULL,
    id_conductor        int               NOT NULL,
    rol_tripulacion     varchar(50)       NOT NULL,
    CONSTRAINT PK_Viaje_Conductor PRIMARY KEY (id_viaje_conductor),
    CONSTRAINT UQ_Viaje_Conductor UNIQUE (id_viaje, id_conductor),
    CONSTRAINT FK_VC_Viaje     FOREIGN KEY (id_viaje)     REFERENCES dbo.Viaje (id_viaje),
    CONSTRAINT FK_VC_Conductor FOREIGN KEY (id_conductor) REFERENCES dbo.Conductores (id_conductor)
);
GO

/* ----------------------------------------------------------------- Pasaje */
IF OBJECT_ID(N'dbo.Pasaje', N'U') IS NULL
CREATE TABLE dbo.Pasaje (
    id_pasaje      int IDENTITY(1,1) NOT NULL,
    fecha_emision  datetime2         NOT NULL CONSTRAINT DF_Pasaje_Fecha DEFAULT (GETDATE()),
    precio_pagado  decimal(8,2)      NOT NULL,
    estado         varchar(20)       NOT NULL CONSTRAINT DF_Pasaje_Estado DEFAULT ('ACTIVO'),
    id_viaje       int               NOT NULL,
    id_cliente     int               NOT NULL,
    id_bus_asiento int               NOT NULL,
    CONSTRAINT PK_Pasaje PRIMARY KEY (id_pasaje),
    CONSTRAINT UQ_Viaje_Asiento UNIQUE (id_viaje, id_bus_asiento),
    CONSTRAINT FK_Pasaje_Viaje   FOREIGN KEY (id_viaje)       REFERENCES dbo.Viaje (id_viaje),
    CONSTRAINT FK_Pasaje_Cliente FOREIGN KEY (id_cliente)     REFERENCES dbo.Cliente (id_cliente),
    CONSTRAINT FK_Pasaje_Asiento FOREIGN KEY (id_bus_asiento) REFERENCES dbo.Bus_Asiento (id_bus_asiento)
);
GO

/* ------------------------------------------------------------- Encomienda */
IF OBJECT_ID(N'dbo.Encomienda', N'U') IS NULL
CREATE TABLE dbo.Encomienda (
    id_encomienda        int IDENTITY(1,1) NOT NULL,
    descripcion_contenido varchar(255)     NOT NULL,
    peso_kg              decimal(6,2)      NOT NULL,
    precio_envio         decimal(8,2)      NOT NULL,
    estado               varchar(30)       NOT NULL CONSTRAINT DF_Encomienda_Estado DEFAULT ('REGISTRADO'),
    fecha_envio          datetime2         NOT NULL CONSTRAINT DF_Encomienda_Fecha DEFAULT (GETDATE()),
    fecha_entrega_real   datetime2         NULL,
    id_viaje             int               NOT NULL,
    id_remitente         int               NOT NULL,
    id_destinatario      int               NOT NULL,
    CONSTRAINT PK_Encomienda PRIMARY KEY (id_encomienda),
    CONSTRAINT FK_Encomienda_Viaje       FOREIGN KEY (id_viaje)       REFERENCES dbo.Viaje (id_viaje),
    CONSTRAINT FK_Encomienda_Remitente   FOREIGN KEY (id_remitente)   REFERENCES dbo.Cliente (id_cliente),
    CONSTRAINT FK_Encomienda_Destinatario FOREIGN KEY (id_destinatario) REFERENCES dbo.Cliente (id_cliente)
);
GO

/* ------------------------------------------------------------------- Pago */
IF OBJECT_ID(N'dbo.Pago', N'U') IS NULL
CREATE TABLE dbo.Pago (
    id_pago          int IDENTITY(1,1) NOT NULL,
    monto_total      decimal(8,2)      NOT NULL,
    metodo_pago      varchar(30)       NOT NULL,
    fecha_pago       datetime2         NOT NULL CONSTRAINT DF_Pago_Fecha DEFAULT (GETDATE()),
    numero_operacion varchar(50)       NULL,
    id_pasaje        int               NULL,
    id_vendedor      int               NULL,
    id_encomienda    int               NULL,
    CONSTRAINT PK_Pago PRIMARY KEY (id_pago),
    CONSTRAINT FK_Pago_Pasaje    FOREIGN KEY (id_pasaje)     REFERENCES dbo.Pasaje (id_pasaje),
    CONSTRAINT FK_Pago_Vendedor  FOREIGN KEY (id_vendedor)   REFERENCES dbo.Usuarios (id_usuario),
    CONSTRAINT FK_Pago_Encomienda FOREIGN KEY (id_encomienda) REFERENCES dbo.Encomienda (id_encomienda)
);
GO

/* -------------------------------------------------------- Cita_Encomienda */
IF OBJECT_ID(N'dbo.Cita_Encomienda', N'U') IS NULL
CREATE TABLE dbo.Cita_Encomienda (
    id_cita          int IDENTITY(1,1) NOT NULL,
    id_cliente       int               NOT NULL,
    id_origen        int               NOT NULL,
    id_destino       int               NOT NULL,
    descripcion      varchar(255)      NOT NULL,
    peso_estimado    decimal(6,2)      NOT NULL CONSTRAINT DF_Cita_Peso DEFAULT (1.0),
    fecha_preferida  date              NOT NULL,
    hora_preferida   varchar(5)        NOT NULL,
    estado           varchar(20)       NOT NULL CONSTRAINT DF_Cita_Estado DEFAULT ('PENDIENTE'),
    fecha_registro   datetime2         NOT NULL CONSTRAINT DF_Cita_Fecha DEFAULT (GETDATE()),
    observaciones    varchar(500)      NULL,
    CONSTRAINT PK_Cita_Encomienda PRIMARY KEY (id_cita),
    CONSTRAINT FK_Cita_Cliente FOREIGN KEY (id_cliente) REFERENCES dbo.Cliente (id_cliente),
    CONSTRAINT FK_Cita_Origen  FOREIGN KEY (id_origen)  REFERENCES dbo.Ciudades (id_ciudad),
    CONSTRAINT FK_Cita_Destino FOREIGN KEY (id_destino) REFERENCES dbo.Ciudades (id_ciudad)
);
GO

/* =====================================================================
   DATOS SEMILLA
   ===================================================================== */

IF NOT EXISTS (SELECT 1 FROM dbo.Roles)
BEGIN
    SET IDENTITY_INSERT dbo.Roles ON;
    INSERT INTO dbo.Roles (id_rol, nombre_rol) VALUES
        (1, 'ADMINISTRADOR'),
        (2, 'VENDEDOR'),
        (3, 'CLIENTE_WEB');
    SET IDENTITY_INSERT dbo.Roles OFF;
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Servicio)
BEGIN
    SET IDENTITY_INSERT dbo.Servicio ON;
    INSERT INTO dbo.Servicio (id_servicio, nombre_servicio, descripcion) VALUES
        (1, 'EJECUTIVO VIP', N'Buses cómodos de 1 o 2 pisos, combinaciones de asientos 140° y 160°'),
        (2, 'PRESIDENCIAL',  N'Buses de lujo en distribución 3 columnas, asientos 160° y 180°'),
        (3, 'PREMIER',       N'Servicio exclusivo de alta gama, asientos ultra confort y privacidad');
    SET IDENTITY_INSERT dbo.Servicio OFF;
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Tipo_Asiento)
BEGIN
    SET IDENTITY_INSERT dbo.Tipo_Asiento ON;
    INSERT INTO dbo.Tipo_Asiento (id_tipo_asiento, descripcion, precio_adicional) VALUES
        (1, N'Regular 140°',  0.00),
        (2, N'Cama Vip 160°', 20.00),
        (3, N'Full Flat 180°', 40.00);
    SET IDENTITY_INSERT dbo.Tipo_Asiento OFF;
END
GO

/* Usuarios de acceso: admin / 123456  y  vendedor1 / 123456 */
IF NOT EXISTS (SELECT 1 FROM dbo.Usuarios)
BEGIN
    SET IDENTITY_INSERT dbo.Usuarios ON;
    INSERT INTO dbo.Usuarios (id_usuario, username, password, nombre, apellido, estado, id_rol) VALUES
        (1, 'admin',     '123456', 'Juan',  'Perez', 'ACTIVO', 1),
        (2, 'vendedor1', '123456', 'Maria', 'Gomez', 'ACTIVO', 2);
    SET IDENTITY_INSERT dbo.Usuarios OFF;
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Ciudades)
BEGIN
    SET IDENTITY_INSERT dbo.Ciudades ON;
    INSERT INTO dbo.Ciudades (id_ciudad, nombre, departamento, estado) VALUES
        (1, 'Chiclayo', 'Lambayeque', 'ACTIVO'),
        (2, 'Lima',     'Lima',       'ACTIVO'),
        (3, 'Trujillo', 'La Libertad','ACTIVO'),
        (4, 'Piura',    'Piura',      'ACTIVO');
    SET IDENTITY_INSERT dbo.Ciudades OFF;
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Conductores)
BEGIN
    SET IDENTITY_INSERT dbo.Conductores ON;
    INSERT INTO dbo.Conductores (id_conductor, dni, nombre, apellido, nro_licencia, estado) VALUES
        (1, '77777777', 'Carlos', 'Ramirez', 'Q-12345678', 'DISPONIBLE');
    SET IDENTITY_INSERT dbo.Conductores OFF;
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Bus)
BEGIN
    SET IDENTITY_INSERT dbo.Bus ON;
    INSERT INTO dbo.Bus (id_bus, placa, marca, modelo, capacidad_asientos, cantidad_pisos, estado, id_servicio) VALUES
        (1, 'T3B-123',  'Scania', 'K410', 12, 1, 'ACTIVO', 1),
        (2, 'T3B-1243', 'Scania', 'K410', 32, 1, 'ACTIVO', 1);
    SET IDENTITY_INSERT dbo.Bus OFF;
END
GO

/* Asientos del bus 1: 12 (fila 1 tipo Cama Vip, resto Regular) */
IF NOT EXISTS (SELECT 1 FROM dbo.Bus_Asiento WHERE id_bus = 1)
INSERT INTO dbo.Bus_Asiento (id_bus, numero_asiento, piso, fila, columna, posicion, estado, id_tipo_asiento, recargo_ubicacion)
SELECT 1,
       n,
       1,
       ((n - 1) / 4) + 1,
       ((n - 1) % 4) + 1,
       'VENTANA',
       'DISPONIBLE',
       CASE WHEN n <= 4 THEN 2 ELSE 1 END,
       0.00
FROM (SELECT TOP (12) ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) AS n
      FROM sys.all_objects) AS numeros;
GO

/* Asientos del bus 2: 32 (filas 1 y 2 tipo Cama Vip, resto Regular) */
IF NOT EXISTS (SELECT 1 FROM dbo.Bus_Asiento WHERE id_bus = 2)
INSERT INTO dbo.Bus_Asiento (id_bus, numero_asiento, piso, fila, columna, posicion, estado, id_tipo_asiento, recargo_ubicacion)
SELECT 2,
       n,
       1,
       ((n - 1) / 4) + 1,
       ((n - 1) % 4) + 1,
       'VENTANA',
       'DISPONIBLE',
       CASE WHEN n <= 8 THEN 2 ELSE 1 END,
       0.00
FROM (SELECT TOP (32) ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) AS n
      FROM sys.all_objects) AS numeros;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Ruta)
BEGIN
    SET IDENTITY_INSERT dbo.Ruta ON;
    INSERT INTO dbo.Ruta (id_ruta, id_origen, id_destino, duracion_horas, precio_base, estado) VALUES
        (1, 1, 2, 12.50, 80.00, 'ACTIVO'),
        (2, 1, 4,  3.50, 30.00, 'ACTIVO');
    SET IDENTITY_INSERT dbo.Ruta OFF;
END
GO

/* Las columnas IDENTITY siguen desde el ultimo id insertado */
DBCC CHECKIDENT ('dbo.Roles',        RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Servicio',     RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Tipo_Asiento', RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Usuarios',     RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Ciudades',     RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Conductores',  RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Bus',          RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Bus_Asiento',  RESEED) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dbo.Ruta',         RESEED) WITH NO_INFOMSGS;
GO

PRINT 'Base MovilBusDB creada con los datos semilla.';
PRINT 'Usuarios: admin/123456 (ADMINISTRADOR) y vendedor1/123456 (VENDEDOR).';
GO
