package com.discoteca.gestion.controller;
import com.discoteca.gestion.entity.*;
import com.discoteca.gestion.repository.*;
import com.discoteca.gestion.security.*;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.List;
@Controller @RequestMapping("/ventas") @RolPermitido(RolNombre.BARTENDER)
public class VentaController {
 private final VentaRepository ventas; private final ProductoRepository productos; private final TurnoRepository turnos; private final UsuarioRepository usuarios; private final MovimientoInventarioRepository movimientos;
 public VentaController(VentaRepository v,ProductoRepository p,TurnoRepository t,UsuarioRepository u,MovimientoInventarioRepository m){ventas=v;productos=p;turnos=t;usuarios=u;movimientos=m;}
 @GetMapping public String index(Model model){model.addAttribute("productos",productos.findAllByActivoTrueOrderByNombreAsc());model.addAttribute("ventas",ventas.findTop20ByOrderByFechaHoraDesc());model.addAttribute("turnoAbierto",turnos.findByEstado(EstadoTurno.ABIERTO).orElse(null));return "ventas/index";}
 @PostMapping("/registrar") @Transactional public String registrar(@RequestParam Long productoId,@RequestParam int cantidad,@RequestParam(required=false) String observacion,HttpSession session,RedirectAttributes flash){
  Turno turno=turnos.findByEstado(EstadoTurno.ABIERTO).orElse(null); if(turno==null){flash.addFlashAttribute("error","No se puede vender: no hay un turno abierto.");return "redirect:/ventas";}
  if(cantidad<1||cantidad>100000){flash.addFlashAttribute("error","La cantidad debe ser positiva.");return "redirect:/ventas";}
  Producto p=productos.buscarParaActualizar(productoId).orElse(null);if(p==null||!p.isActivo()){flash.addFlashAttribute("error","El producto no existe o está inactivo.");return "redirect:/ventas";}if(p.getStock()<cantidad){flash.addFlashAttribute("error","Inventario insuficiente. Existencias disponibles: "+p.getStock()+".");return "redirect:/ventas";}
  if(observacion!=null&&observacion.length()>200){flash.addFlashAttribute("error","La observación admite máximo 200 caracteres.");return "redirect:/ventas";}
  Usuario usuario=usuarios.findById(((SesionUsuario)session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO)).getId()).orElseThrow();
  Venta v=new Venta();v.setTurno(turno);v.setUsuario(usuario);v.setObservacion(observacion==null?null:observacion.trim());DetalleVenta d=new DetalleVenta();d.setVenta(v);d.setProducto(p);d.setCantidad(cantidad);d.setPrecioUnitario(p.getPrecio());d.recalcularSubtotal();v.getDetalles().add(d);v.setTotal(d.getSubtotal());ventas.save(v);
  p.setStock(p.getStock()-cantidad);productos.save(p);MovimientoInventario mov=new MovimientoInventario();mov.setProducto(p);mov.setTipo(TipoMovimiento.SALIDA);mov.setCantidad(cantidad);mov.setStockResultante(p.getStock());mov.setMotivo("Venta simulada #"+v.getId());mov.setUsuario(usuario);mov.setTurno(turno);movimientos.save(mov);
  flash.addFlashAttribute("exito","Venta simulada #"+v.getId()+" registrada. Total: $ "+v.getTotal()+". No se procesó ningún pago real.");return "redirect:/ventas";
 }
}
