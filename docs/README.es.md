<div align="center">

# Trash Removal

**Limpiador Open-Source, 100 % Gratis y Sin Fines de Lucro de Basura de Operadores y Telemetría en Android**

[![Android CI](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml/badge.svg)](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml)
[![Licencia: GPL v3](https://img.shields.io/badge/License-GPLv3-emerald.svg)](../LICENSE)
[![Android API](https://img.shields.io/badge/Android-7.0%20a%2015%2B%20(API%2024--34)-blue.svg)](#compatibilidad)
[![Cero Telemetría](https://img.shields.io/badge/Permiso%20INTERNET-NINGUNO-brightgreen.svg)](#garantía-de-privacidad)

**Leer en otros idiomas:**  
[English](../README.md) | **Español** | [中文 (简体)](README.zh.md) | [हिन्दी](README.hi.md) | [العربية](README.ar.md)

</div>

---

## Objetivo
**Trash Removal** permite a cualquier usuario de Android en el mundo detectar, eliminar, congelar o restaurar bloatware de operadores/tiendas de telefonía, instaladores silenciosos (*Digital Turbine / DT Ignite*, *ironSource Aura / AppCloud*, *Meta App Installer*) y telemetría/publicidad innecesaria de fabricantes — **sin root y sin tocar el sistema operativo**.

## Misión
Hacer que la privacidad móvil y un teléfono limpio estén al alcance de todos mediante una sola APK abierta, clara, intuitiva, **100 % gratuita y sin fines de lucro**, que respeta siempre el consentimiento del usuario y no recopila ni un solo byte de información.

## Visión
Un mundo donde los teléfonos pertenezcan únicamente a sus dueños — libres de instaladores ocultos de operadores, rastreo en segundo plano y tiendas forzadas — manteniendo intactos el sistema operativo, la SIM/eSIM, las llamadas y la seguridad.

---

## Garantía de Privacidad (100 % Gratis, Sin Fines de Lucro y Cero Telemetría)
- **Sin permiso `INTERNET`:** Verificado automáticamente en cada ejecución de CI (`aapt2 dump permissions`). La app no puede enviar datos a ningún servidor.
- **Sin anuncios, sin rastreadores, sin pagos:** 100 % libre bajo licencia **GNU GPL v3.0** (Copyright © 2026).
- **100 % Offline:** La base de datos global de operadores y telemetría viene integrada dentro de la propia APK.

## Protección Estricta del Sistema Operativo y SIM/eSIM
Trash Removal **nunca** modifica `/system`, `/vendor` ni particiones de solo lectura. Una lista inviolable de doble capa (`CoreOsAllowlist`, estática + verificación dinámica en tiempo real) bloquea permanentemente:
- **SIM / eSIM / Telefonía:** SIM Toolkit (`com.android.stk*`, `com.hihonor.stk`, `com.huawei.stk`), `CarrierConfig`, `CarrierDefaultApp`, `eUICC`, IMS/VoLTE/Llamadas Wi-Fi, Marcador, SMS y llamadas de emergencia. Nunca son elegibles para eliminar porque dañarían la SIM o la señal.
- **Estabilidad del OS:** `SystemUI`, `Ajustes`, `PackageInstaller`, `PermissionController`, Google Play Services, Launcher activo, Teclado activo (IME), procesos persistentes y overlays RRO.
- **100 % Reversible:** En Android 9+, puedes restaurar en **1 toque** (individual, selectivo o todo a la vez). En Android 7.0–8.1 (API 24–27), las apps de sistema se congelan (`disable-user`) para garantizar restauración total sin formatear.

---

## Guía Paso a Paso

### 1. Instalar Trash Removal y Shizuku
1. Descarga la última APK desde [GitHub Actions / Releases](https://github.com/FreddyRamirez202/trash-removal/actions) e instálala.
2. Abre **Trash Removal** → usa los enlaces oficiales (**Sitio oficial**, **Google Play** o **Repo GitHub**) para instalar **Shizuku**.

### 2. Activar Shizuku (Sin Root)
1. Activa las **Opciones de desarrollador** (*Ajustes → Acerca del teléfono → toca 7 veces Número de compilación*).
2. Abre **Shizuku** → **Emparejamiento** → ve a **Opciones de desarrollador → Depuración inalámbrica → Vincular con código**.
3. Ingresa el código de 6 dígitos en la notificación de Shizuku y pulsa **Iniciar**.
4. **Consejos según marca:**
   - **Xiaomi / Redmi / POCO:** Activa también *"Depuración USB (Ajustes de seguridad)"*.
   - **Honor / Huawei (MagicOS / EMUI):** Activa *"Permitir depuración ADB en modo solo carga"* para que Shizuku no se cierre al desconectar el cable USB.
5. Vuelve a **Trash Removal**, pulsa **Conceder permiso a Shizuku** y luego **Actualizar estado**.

### 3. Escanear y Elegir qué Hacer
Pulsa **Escanear basura y telemetría**. Antes de tocar nada verás la explicación clara de cada app y **3 decisiones explícitas**:
1. **Quitar toda la basura recomendada:** Elimina solo basura segura de operadores, instaladores silenciosos y anuncios.
2. **Quitar seleccionados y mantener el resto:** Marca exactamente qué quitar y qué conservar (cualquier elemento *Avanzado* o heurístico pide confirmación extra y usa modo Congelar).
3. **No quitar nada:** Deja tu teléfono 100 % intacto.

### 4. Progreso en Vivo, Guardián de Persistencia y Deshacer
- Observa en tiempo real cada paquete que se limpia.
- Todo lo eliminado pasa al **Guardián de Persistencia** (pestaña **Protegidos**), que vigila reinicios y actualizaciones OTA/parches de seguridad (re-limpia automáticamente con Root o Shizuku activo, o te avisa para re-limpiar en 1 toque).
- **Deshacer cuando quieras:** Desde **Protegidos** puedes restaurar un paquete individual, seleccionar varios por partes o pulsar **Deshacer y restaurar todo**.

---

## Compatibilidad
- **Android 7.0 Nougat hasta Android 15+ (API 24–34+)**
- Probado en operadores globales y fabricantes como Honor, Xiaomi/Redmi/POCO, Samsung, Motorola y OPPO/Realme.

## Compilar desde el Código Fuente
```bash
git clone https://github.com/FreddyRamirez202/trash-removal.git
cd trash-removal
./gradlew testDebugUnitTest assembleDebug
```

## Licencia
Copyright © 2026 FreddyRamirez202 y Colaboradores.  
Licenciado bajo **GNU General Public License v3.0 o posterior (GPL-3.0-or-later)**. Ver [LICENSE](../LICENSE) y [NOTICE](../NOTICE).
