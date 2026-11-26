# para revisar — backend VentaRápida

## WebClientConfig.java.service-ventas

Archivo sacado de `service-ventas/src/main/java/.../config/WebClientConfig.java`.

**Motivo:** definía un bean llamado `webClientBuilder`, el mismo nombre que ya define
`WebConfig.java` en el mismo paquete. Spring Boot no permite registrar dos beans con el
mismo nombre, así que `service-ventas` **no arrancaba** (`BeanDefinitionOverrideException`).

Se conservó la versión de `WebConfig.java` porque es la que agrega el token de servicio
(`ServiceTokenProvider`) a las llamadas entre microservicios, que es lo que necesita este
servicio para hablar con catálogo, inventario y pagos.

No se borró nada: si más adelante se quiere recuperar, está aquí y también en el historial de Git.
