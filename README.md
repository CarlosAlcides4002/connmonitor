# ConnMonitor

App Android de monitoreo de conectividad y ubicación para flota con MDM (ManageEngine).

## Estado
- Fase 1: configuración del MDM, cola local (Room) y pantalla de diagnóstico.
- Fase 2: servicio en primer plano (ubicación), lectura de conectividad y ubicación, arranque al encender el equipo.
- Fase 3 (pendiente): backend de ingesta y envío por lotes.

## Configuración administrada (MDM)
Claves: `server_url`, `device_id`, `device_token`, `send_interval_seconds`.

## Desarrollo
En compilaciones debug, si el MDM no entrega configuración, se usa `config/DebugConfig.kt`.
Usa un token de prueba revocable; no subas tokens reales a Git.
