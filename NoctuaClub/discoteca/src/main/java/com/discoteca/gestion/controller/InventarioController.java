package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.*;
import com.discoteca.gestion.repository.*;
import com.discoteca.gestion.security.*;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
@RequestMapping("/inventario")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.BARTENDER})
public class InventarioController {
    private final ProductoRepository productos;
    private final MovimientoInventarioRepository movimientos;
    private final UsuarioRepository usuarios;
    private final TurnoRepository turnos;
    public InventarioController(ProductoRepository productos, MovimientoInventarioRepository movimientos, UsuarioRepository usuarios, TurnoRepository turnos) {
        this.productos=productos; this.movimientos=movimientos; this.usuarios=usuarios; this.turnos=turnos;
    }
    @GetMapping public String listar(Model model, HttpSession session) {
        boolean admin=rol(session)==RolNombre.PROPIETARIO;
        model.addAttribute("productos", productos.findAllByOrderByNombreAsc());
        model.addAttribute("movimientos", movimientos.findTop20ByOrderByFechaHoraDesc());
        model.addAttribute("categorias", CategoriaProducto.values());
        model.addAttribute("producto", new Producto());
        model.addAttribute("puedeAdministrar", admin);
        return "inventario/index";
    }
    @PostMapping("/guardar") @RolPermitido(RolNombre.PROPIETARIO)
    public String guardar(@Valid @ModelAttribute("producto") Producto producto, BindingResult br, RedirectAttributes flash, Model model) {
        if(br.hasErrors()) { model.addAttribute("productos",productos.findAllByOrderByNombreAsc()); model.addAttribute("movimientos",movimientos.findTop20ByOrderByFechaHoraDesc()); model.addAttribute("categorias",CategoriaProducto.values()); model.addAttribute("puedeAdministrar",true); return "inventario/index"; }
        producto.setActivo(true); productos.save(producto); flash.addFlashAttribute("exito","Producto guardado correctamente."); return "redirect:/inventario";
    }
    @PostMapping("/{id}/estado") @RolPermitido(RolNombre.PROPIETARIO)
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes flash) {
        Producto p=productos.findById(id).orElse(null); if(p==null){flash.addFlashAttribute("error","Producto no encontrado.");return "redirect:/inventario";} p.setActivo(!p.isActivo()); productos.save(p); flash.addFlashAttribute("exito","Estado del producto actualizado."); return "redirect:/inventario";
    }
    @PostMapping("/movimiento") @Transactional
    public String movimiento(@RequestParam Long productoId,@RequestParam TipoMovimiento tipo,@RequestParam int cantidad,@RequestParam String motivo,HttpSession session,RedirectAttributes flash) {
        if(rol(session)!=RolNombre.PROPIETARIO){flash.addFlashAttribute("error","Solo Propietario puede registrar entradas o ajustes de inventario.");return "redirect:/inventario";}
        if(cantidad<1 || motivo==null || motivo.isBlank() || motivo.length()>150){flash.addFlashAttribute("error","Indica una cantidad positiva y un motivo de máximo 150 caracteres.");return "redirect:/inventario";}
        Producto p=productos.buscarParaActualizar(productoId).orElse(null); if(p==null){flash.addFlashAttribute("error","Producto no encontrado.");return "redirect:/inventario";}
        int nuevo=p.getStock(); if(tipo==TipoMovimiento.ENTRADA)nuevo+=cantidad; else if(tipo==TipoMovimiento.SALIDA)nuevo-=cantidad; else nuevo=cantidad;
        if(nuevo<0){flash.addFlashAttribute("error","No hay existencias suficientes para esa salida.");return "redirect:/inventario";}
        p.setStock(nuevo); productos.save(p); MovimientoInventario m=new MovimientoInventario();m.setProducto(p);m.setTipo(tipo);m.setCantidad(cantidad);m.setStockResultante(nuevo);m.setMotivo(motivo.trim());m.setUsuario(usuarios.findById(usuario(session)).orElseThrow());turnos.findByEstado(EstadoTurno.ABIERTO).ifPresent(m::setTurno);movimientos.save(m);
        flash.addFlashAttribute("exito","Movimiento registrado. Existencias actuales: "+nuevo+".");return "redirect:/inventario";
    }
    private RolNombre rol(HttpSession s){return ((SesionUsuario)s.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO)).getRol();}
    private Long usuario(HttpSession s){return ((SesionUsuario)s.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO)).getId();}
}
