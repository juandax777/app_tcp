# App TCP con Balanceador

Este proyecto ahora incluye:

- `Balanceador` en puerto fijo `9090`.
- `Workers` TCP en `9091..N`.
- Cliente que se conecta al balanceador y recibe redireccion.
- Auto-recuperacion: si un worker se cierra, el balanceador crea otro en su slot.

## Componentes

- `org.vinni.balanceador.gui.PrincipalLb`: UI del balanceador.
- `org.vinni.servidor.gui.PrincipalSrv`: servidor worker (soporta `Servidor #n` y estado conectado al balanceador).
- `org.vinni.cliente.gui.PrincipalCli`: cliente con reintentos y redireccion por LB.

## Flujo

1. El cliente abre conexion a `9090` y envia `CLIENT:HELLO:<token>:<id>`.
2. El balanceador responde `LB:REDIRECT:host:port`.
3. El cliente conecta al worker asignado y continua protocolo normal.

## Ejecucion rapida

1. Iniciar `org.vinni.App` (abre el balanceador).
2. En el balanceador, pulsa `INICIAR LB`.
3. Abre uno o varios `PrincipalCli`.

## Politicas de balanceo incluidas

- Afinidad por cliente (sticky session): el balanceador intenta mantener al cliente en el mismo worker usando su `token`.
- Balanceo por menor carga: si no hay afinidad valida, se asigna el worker con menos clientes activos (`getClientesActivos()`).
- Pool minimo y maximo de workers: mantiene al menos 2 workers activos y escala hasta un maximo de 6.
- Autoescalado por carga: cuando la carga promedio de los workers activos es `>= 3` clientes, se crea un nuevo worker.
- Auto-recuperacion por slot: si un worker se cae o se cierra, se recrea automaticamente en su mismo `id` y puerto.

## Politicas de conexion del cliente

- Reintentos de cliente: maximo 5 intentos, timeout por intento y espera entre intentos.
