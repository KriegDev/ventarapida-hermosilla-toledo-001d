package com.punto_de_venta.service_catalogo.service;

import java.util.List;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.punto_de_venta.service_catalogo.model.Producto;
import com.punto_de_venta.service_catalogo.repository.ProductoRepository;

import jakarta.transaction.Transactional;

@Service
public class ProductoService {

    @Autowired
    private ProductoRepository productoRepository;

    @Transactional
    public Producto crearProducto(Producto producto){
        // El id lo asigna la base de datos. Si llega uno desde el navegador,
        // Spring Data lo toma como un registro ya existente y hace un UPDATE
        // (merge) en vez de un INSERT, lo que termina en el error
        // "Row was already updated or deleted by another transaction".
        producto.setId(null);
        return productoRepository.save(producto);
    }

    public List<Producto> listarProductos(){
        return productoRepository.findAll();
    }

    public Producto buscarProductoId(Long id){
        return productoRepository.findById(id)
        .orElseThrow(()-> new RuntimeException("El producto no existe") );
    }

    public Producto buscarProductoSku(String sku){
        Producto productoId = productoRepository.findBySku(sku);
        if(productoId != null){
            return productoId;
        }else{
            throw new RuntimeException("El Producto no existe");
        }
    }

    public Boolean existe (Long id){
        Producto productoId = productoRepository.findById(id).orElse(null);
        if(productoId != null){
            return true;
        }else{
            return false;
        }
    } 

    @Transactional
    public Producto actualizarProducto(Long id, Producto producto){
        Producto productoExistente = productoRepository.findById(id)
        .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

            productoExistente.setSku(producto.getSku());
            productoExistente.setNombre(producto.getNombre());
            productoExistente.setDescripcion(producto.getDescripcion());
            productoExistente.setPrecioBase(producto.getPrecioBase());
            productoExistente.setGranel(producto.getGranel());
            productoExistente.setCategoria(producto.getCategoria());
            return productoRepository.save(productoExistente);
    }
    @Transactional
    public String eliminarProducto(Long id){
        Producto producto = productoRepository.findById(id)
        .orElseThrow(() -> new RuntimeException("La id del producto que desea eliminar no existe"));
        productoRepository.delete(producto);
        return "El producto ha sido eliminado exitosamente";
    }

    
}
