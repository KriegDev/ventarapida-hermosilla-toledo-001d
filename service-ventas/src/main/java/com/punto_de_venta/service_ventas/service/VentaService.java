package com.punto_de_venta.service_ventas.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.punto_de_venta.service_ventas.dto.MovimientoDTO;
import com.punto_de_venta.service_ventas.dto.PagoDTO;
import com.punto_de_venta.service_ventas.dto.ProductoDTO;
import com.punto_de_venta.service_ventas.model.Detalle;
import com.punto_de_venta.service_ventas.model.Orden;
import com.punto_de_venta.service_ventas.repository.OrdenRepository;

import jakarta.transaction.Transactional;
import reactor.core.publisher.Mono;

@Service
public class VentaService {

    @Autowired
    private OrdenRepository ordenRepository;

    @Autowired
    private WebClient.Builder webClientBuilder;

    @Transactional
    public Orden procesarVenta(Orden orden){
        Long totalOrden = 0L;

        // Estado que pidió la pantalla (el punto de venta manda "PAGADO"
        // porque cobra en el momento; la tienda manda "PENDIENTE_PAGO").
        String estadoSolicitado = orden.getStatus();

        for (Detalle detalle : orden.getDetalles()) {
            detalle.setOrden(orden);

            ProductoDTO prod = webClientBuilder.build()
            .get().uri("http://localhost:4425/api/v1/productos/"+detalle.getIdProducto())
            .retrieve()
            .bodyToMono(ProductoDTO.class).block();

            if (prod != null) {
                // El catálogo guarda el precio base, pero la tienda y el punto de
                // venta muestran ese precio con un 10 % de descuento (lo calcula
                // lib/api.js en el frontend). Para que el cliente pague lo que
                // vio en pantalla, aquí se aplica la MISMA regla.
                // Se usa aritmética entera (x * 9 / 10) para no redondear nunca.
                Long precioBase = (prod.getPrecioBase() != null) ? prod.getPrecioBase() : 0L;
                Long precioConDescuento = precioBase * 9 / 10;

                detalle.setPrecioUnitario(precioConDescuento);
                detalle.setDatosProducto(prod);
            }

            webClientBuilder.build()
            .post()
            .uri("http://localhost:4425/api/v1/movimiento-inventario/nuevo/"+detalle.getIdProducto())
            .bodyValue(new MovimientoDTO("Salida", detalle.getCantidad(), LocalDateTime.now()))
            .retrieve()
            .onStatus(HttpStatusCode::isError, response -> {
                return Mono.error(new RuntimeException("Error al actualizar inventario"));
            }).bodyToMono(Void.class).block();

            Long precio = (detalle.getPrecioUnitario()!= null) ? detalle.getPrecioUnitario() :0L;

            totalOrden+=Math.round(precio* detalle.getCantidad().doubleValue());
        }
        orden.setMontoTotal(totalOrden);
        orden.setFechaVenta(LocalDate.now());
        orden.setStatus("Pendiente");

        System.out.println("DEBUG: id pago: "+orden.getIdMetodoPago());

        try{
            webClientBuilder.build()
            .post()
            .uri("http://localhost:4425/api/v1/pago/procesar")
            .bodyValue(new PagoDTO(orden.getNumeroOrden(), totalOrden, orden.getIdMetodoPago()))
            .retrieve()
            .bodyToMono(Void.class).block();

            // Si la pantalla pidió un estado concreto y el pago salió bien, se
            // respeta; antes se forzaba siempre PENDIENTE_PAGO y una venta
            // cobrada en el mesón quedaba como pendiente (y no sumaba en el
            // total recaudado del panel).
            if (estadoSolicitado != null && !estadoSolicitado.isBlank()) {
                orden.setStatus(estadoSolicitado);
            } else {
                orden.setStatus("PENDIENTE_PAGO");
            }
        } catch (Exception e){
            orden.setStatus("Pago Rechazado");
            throw new RuntimeException("Venta Cancelada: Error en la pasarela de pago "+e.getMessage());
        }

        return ordenRepository.save(orden);
    }

    public Orden buscarPorId(Long id){
        Orden orden = ordenRepository.findById(id).orElseThrow(()-> new RuntimeException("Orden no encontrada con ID: "+id));
        enriquecerOrden(orden);
        return orden;
    }

    public Orden buscarPorNumeroOrden(Long nro){
        Orden orden = ordenRepository.findByNumeroOrden(nro).orElseThrow(()-> new RuntimeException("Orden no encontrada con el Número: "+nro));
        enriquecerOrden(orden);
        return orden;
    }

    public List<Orden> listarPorStatus(String status){
        List<Orden> ordenes = ordenRepository.findByStatus(status);

        ordenes.forEach(this::enriquecerOrden);

        return ordenes;
    }

    private void enriquecerOrden(Orden orden){
        for (Detalle detalle : orden.getDetalles()) {
            try{
                ProductoDTO prod = webClientBuilder.build()
                    .get()
                    .uri("http://localhost:4425/api/v1/productos/"+detalle.getIdProducto())
                    .retrieve()
                    .bodyToMono(ProductoDTO.class).block();

                detalle.setDatosProducto(prod);
                
            } catch (Exception e){
                detalle.setDatosProducto("Información de catálogo no disponible");
            }
        }
    }

    public List<Orden> listarOrdenes() {
        List<Orden> listaOrdenes = ordenRepository.findAll();
        listaOrdenes.forEach(this::enriquecerOrden);
        return listaOrdenes;
    }

    /**
     * Cambia el estado de una orden (por ejemplo a PAGADO, FINALIZADO o
     * CANCELADO).
     *
     * Se agregó para la Evaluación Parcial 3: el panel podía cobrar y anular
     * una venta, pero el backend no tenía ninguna forma de guardar ese cambio
     * de estado.
     */
    @Transactional
    public Orden actualizarStatus(Long id, String status) {
        Orden orden = ordenRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Orden no encontrada con ID: " + id));

        if (status == null || status.isBlank()) {
            throw new RuntimeException("Debe indicar el nuevo estado de la orden.");
        }

        orden.setStatus(status);
        return ordenRepository.save(orden);
    }
}
