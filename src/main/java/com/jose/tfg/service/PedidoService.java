package com.jose.tfg.service;

import com.jose.tfg.model.*;
import com.jose.tfg.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepo;
    private final PedidoItemRepository itemRepo;
    private final PedidoEstadoHistorialRepository historialRepo;
    private final PagoRepository pagoRepo;
    private final IncidenciaRepository incidenciaRepo;
    private final EtiquetaEnvioRepository etiquetaRepo;
    private final EmailService emailService;
    private final StlFinalGeneratorService stlFinalGeneratorService;

    public PedidoService(PedidoRepository pedidoRepo,PedidoItemRepository itemRepo,
                         PedidoEstadoHistorialRepository historialRepo,PagoRepository pagoRepo,
                         IncidenciaRepository incidenciaRepo,EtiquetaEnvioRepository etiquetaRepo,
                         EmailService emailService,
                         StlFinalGeneratorService stlFinalGeneratorService) {
        this.pedidoRepo= pedidoRepo;
        this.itemRepo = itemRepo;
        this.historialRepo = historialRepo;
        this.pagoRepo = pagoRepo;
        this.incidenciaRepo =incidenciaRepo;
        this.etiquetaRepo= etiquetaRepo;
        this.emailService= emailService;
        this.stlFinalGeneratorService =stlFinalGeneratorService;
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarPedidosUsuario(Usuario u) {
        if (u == null) throw new RuntimeException("Falta usuario");
        if (u.getId() == null) return List.of();
        //hay quye traer los items en la consulta pq el grid puede acceder a p.getItems() fuera de una sesión JPA
        return pedidoRepo.findByCliente_IdOrderByFechaCreacionDescConItems(u.getId());
    }

    @Transactional(readOnly= true)
    public List<Pedido> listarTodosOrdenFecha() {
        List<Pedido> lista =pedidoRepo.findAllByOrderByFechaCreacionAsc();
        lista.removeIf(p -> p.getEstado() == PedidoEstado.CANCELADO);
        return lista;
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarSinAsignar() {
        List<Pedido> lista= pedidoRepo.findByEmpleadoAsignadoIsNullOrderByFechaCreacionAsc();
        lista.removeIf(p -> p.getEstado() ==PedidoEstado.CANCELADO);
        return lista;
    }

    @Transactional(readOnly =true)
    public List<Pedido> listarSinAsignarPagados() {


        List<Pedido> lista=pedidoRepo.findByEmpleadoAsignadoIsNullOrderByFechaCreacionAsc();

        lista.removeIf(
                pedido -> pedido.getEstado() != PedidoEstado.PENDIENTE || getEstadoPagoPedido(pedido.getId()) != PagoEstado.PAGADO
        );


        return lista;
    }


    @Transactional
    public void marcarAvisoColaEnviado(List<Long> pedidoIds,LocalDateTime fechaAviso){

        if (pedidoIds ==null || pedidoIds.isEmpty() || fechaAviso == null) {
            return;
        }


        List<Pedido> pedidos=pedidoRepo.findAllById(pedidoIds);


        for (Pedido pedido : pedidos) {
            pedido.setFechaUltimoAvisoCola(fechaAviso);
        }



        pedidoRepo.saveAll(
                pedidos
        );
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarAsignadosA(Usuario empleado) {
        if (empleado == null) throw new RuntimeException("Falta empleado");
        List<Pedido> lista =pedidoRepo.findByEmpleadoAsignado_IdOrderByFechaCreacionAsc(empleado.getId());
        lista.removeIf(p -> p.getEstado() == PedidoEstado.CANCELADO);
        return lista;
    }


    @Transactional(readOnly = true)
    public boolean puedeClienteAbrirIncidencia(Pedido pedido,Usuario cliente) {

        if (pedido == null || cliente == null) return false;


        if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(cliente.getId())) return false;


        if (pedido.getEstado() ==PedidoEstado.CANCELADO) return false;


        PagoEstado estadoPago =getEstadoPagoPedido(pedido.getId());
        if (estadoPago != PagoEstado.PAGADO) return false;


        return pedido.getEstado() == PedidoEstado.ASIGNADO
                || pedido.getEstado() == PedidoEstado.PREPARANDO_ARCHIVOS
                || pedido.getEstado() == PedidoEstado.IMPRIMIENDO
                || pedido.getEstado() == PedidoEstado.FINALIZADO
                || pedido.getEstado() == PedidoEstado.ENVIADO
                || pedido.getEstado() == PedidoEstado.BLOQUEADO;
    }




    @Transactional(readOnly = true)
    public Pedido verPedidoSiPermite(Usuario quien,Long pedidoId) {


        Pedido p = pedidoRepo.findByIdConItems(pedidoId).orElse(null);
        if (p == null) return null;

        if (quien == null) return null;

        if (quien.getRol() ==Rol.ADMINISTRADOR) return p;


        if (quien.getRol() == Rol.EMPLEADO) return p;


        if (quien.getRol()== Rol.CLIENTE) {
            if (p.getCliente() == null) return null;
            if (!p.getCliente().getId().equals(quien.getId())) return null;
            return p;
        }


        return null;
    }




    @Transactional(readOnly =true)
    public List<PedidoAccion> accionesDisponibles(Long pedidoId,Usuario quien) {


        Pedido p= pedidoRepo.findByIdConItems(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        if (quien == null) return List.of();


        boolean esAdmin =quien.getRol() == Rol.ADMINISTRADOR;
        boolean esEmpleado = quien.getRol() == Rol.EMPLEADO;
        boolean esEmpleadoAsignado=esEmpleado
                && p.getEmpleadoAsignado() != null
                && p.getEmpleadoAsignado().getId().equals(quien.getId());


        if (!esAdmin && !esEmpleadoAsignado && !(quien.getRol() == Rol.EMPLEADO && p.getEmpleadoAsignado() == null)) {
            return List.of();
        }

        boolean pagoOk =tienePagoAprobado(p.getId());
        boolean hayIncidencias= tieneIncidenciaAbierta(p.getId());
        boolean tieneEtiqueta = tieneEtiquetaGenerada(p.getId());

        List<PedidoAccion> out= new ArrayList<>();

        switch (p.getEstado()) {
            case PENDIENTE -> {
                if (p.getEmpleadoAsignado() == null && (esAdmin || esEmpleado) && pagoOk) {
                    out.add(PedidoAccion.ASIGNARME);
                }
                out.add(PedidoAccion.CANCELAR);
            }
            case ASIGNADO -> {
                if (pagoOk && !hayIncidencias) {
                    out.add(PedidoAccion.MARCAR_PREPARANDO_ARCHIVOS);
                }

                out.add(PedidoAccion.BLOQUEAR);
                out.add(PedidoAccion.CANCELAR);
            }
            case PREPARANDO_ARCHIVOS -> {
                if (pagoOk && !hayIncidencias && todosLosItemsGenerados(p)) {
                    out.add(PedidoAccion.MARCAR_IMPRIMIENDO);
                }
                out.add(PedidoAccion.BLOQUEAR);
                out.add(PedidoAccion.CANCELAR);
            }
            case IMPRIMIENDO -> {
                if (pagoOk && !hayIncidencias) {
                    out.add(PedidoAccion.MARCAR_FINALIZADO);
                }

                out.add(PedidoAccion.BLOQUEAR);
            }
            case FINALIZADO -> {
                if (pagoOk && !hayIncidencias && tieneEtiqueta) {
                    out.add(PedidoAccion.MARCAR_ENVIADO);
                }
                out.add(PedidoAccion.BLOQUEAR);
            }
            case BLOQUEADO -> {
                out.add(PedidoAccion.REABRIR);
                out.add(PedidoAccion.CANCELAR);
            }
            case ENVIADO, CANCELADO -> {
            }
        }

        return out;
    }

    @Transactional
    public Pedido ejecutarAccion(Long pedidoId, Usuario quien, PedidoAccion accion, String motivo) {

        if (quien ==null) throw new RuntimeException("Falta usuario");

        Pedido p= pedidoRepo.findByIdConItems(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        validarPermisoWorkflow(p, quien,accion);

        switch (accion) {
            case ASIGNARME -> ejecutarAsignacion(p, quien,motivo);

            case MARCAR_PREPARANDO_ARCHIVOS -> {
                exigirPagoParaTrabajo(p);
                exigirSinIncidenciasAbiertas(p);
                cambiarEstadoControlado(p, PedidoEstado.PREPARANDO_ARCHIVOS, quien, motivo, "MANUAL");
            }


            case MARCAR_IMPRIMIENDO -> {
                exigirPagoParaTrabajo(p);
                exigirSinIncidenciasAbiertas(p);
                if (!todosLosItemsGenerados(p)) {
                    throw new RuntimeException("No todos los items tienen el STL generado");
                }
                cambiarEstadoControlado(p,PedidoEstado.IMPRIMIENDO, quien, motivo, "MANUAL");
            }

            case MARCAR_FINALIZADO -> {
                exigirSinIncidenciasAbiertas(p);
                if (!todosLosItemsGenerados(p)) {
                    throw new RuntimeException("No puedes finalizar: aún faltan STL por generar");
                }
                cambiarEstadoControlado(p, PedidoEstado.FINALIZADO, quien, motivo, "MANUAL");
            }

            case MARCAR_ENVIADO -> {
                exigirSinIncidenciasAbiertas(p);
                if (!tieneEtiquetaGenerada(p.getId())) {
                    throw new RuntimeException("No puedes marcar enviado sin etiqueta / tracking");
                }
                cambiarEstadoControlado(p, PedidoEstado.ENVIADO, quien, motivo, "MANUAL");
            }



            case BLOQUEAR -> {
                exigirMotivoSiHaceFalta(accion, motivo);
                cambiarEstadoControlado(p, PedidoEstado.BLOQUEADO, quien, motivo, "MANUAL");
            }

            case REABRIR -> reabrirPedidoSegunContexto(p, quien, motivo);

            case CANCELAR -> {
                exigirMotivoSiHaceFalta(accion, motivo);
                cambiarEstadoControlado(p, PedidoEstado.CANCELADO, quien, motivo, "MANUAL");
            }

            default -> throw new RuntimeException("Accion no soportada");

        }

        return pedidoRepo.save(p);
    }



    @Transactional
    public Pedido asignarmePedido(Long pedidoId,Usuario empleado) {
        return ejecutarAccion(pedidoId, empleado, PedidoAccion.ASIGNARME, "Asignacion manual");
    }

    @Transactional
    public Pedido cambiarEstado(Long pedidoId, Usuario quien, PedidoEstado nuevo) {

        Pedido p=pedidoRepo.findByIdConItems(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        PedidoAccion accion = mapearEstadoAAccion(p.getEstado(), nuevo);
        if (accion == null) {
            throw new RuntimeException("Ese cambio directo de estado ya no está permitido");
        }

        return ejecutarAccion(pedidoId, quien, accion, "Cambio lanzado desde método antiguo");
    }


    @Transactional
    public PedidoItem aplicarJsonAlStl(Long itemId,Usuario quien) {


        PedidoItem it= itemRepo.findByIdCompleto(itemId)
                .orElseThrow(() -> new RuntimeException("Item no encontrado"));


        validarPermisoTecnico(it.getPedido(), quien);
        exigirPedidoOperable(it.getPedido());
        try {

            it.setEstadoGeneracion(EstadoGeneracionStl.JSON_APLICADO);
            it.setErrorGeneracion(null);
            itemRepo.save(it);

            moverPedidoATecnicoSiProcede(it.getPedido(),quien, "Preparacion tecnica iniciada");


            String rutaRelativaGenerada = stlFinalGeneratorService.generarStlFinal(it);



            it.setStlGeneradoRuta(rutaRelativaGenerada);
            it.setEstadoGeneracion(EstadoGeneracionStl.GENERADO);
            it.setGeneradoEn(LocalDateTime.now());
            it.setErrorGeneracion(null);
            itemRepo.save(it);


            recalcularEstadoPedidoDesdeItems(it.getPedido().getId(), quien,"Revision automatica tras generar STL");

            return it;

        } catch (Exception ex) {
            it.setEstadoGeneracion(EstadoGeneracionStl.ERROR);
            it.setErrorGeneracion(recortarError(ex.getMessage()));
            itemRepo.save(it);


            bloquearPorErrorTecnico(it.getPedido(), quien, "Error generando STL: " + recortarError(ex.getMessage()));

            throw new RuntimeException("No se pudo generar el STL final: " + ex.getMessage(), ex);
        }
    }

    @Transactional
    public PedidoItem marcarStlGenerado(Long itemId, Usuario quien) {

        PedidoItem it=itemRepo.findByIdCompleto(itemId)
                .orElseThrow(() -> new RuntimeException("Item no encontrado"));

        validarPermisoTecnico(it.getPedido(), quien);
        exigirPedidoOperable(it.getPedido());
        it.setEstadoGeneracion(EstadoGeneracionStl.GENERADO);
        it.setGeneradoEn(LocalDateTime.now());
        it.setErrorGeneracion(null);
        itemRepo.save(it);


        recalcularEstadoPedidoDesdeItems(it.getPedido().getId(), quien, "Revisión automática tras marcar item listo");

        return it;
    }





    @Transactional
    public PedidoItem marcarErrorGeneracion(Long itemId, Usuario quien,String error) {

        PedidoItem it = itemRepo.findByIdCompleto(itemId)
                .orElseThrow(() -> new RuntimeException("Item no encontrado"));

        validarPermisoTecnico(it.getPedido(), quien);
        exigirPedidoOperable(it.getPedido());
        String msg = error == null || error.isBlank() ? "Error manual" : error.trim();

        it.setEstadoGeneracion(EstadoGeneracionStl.ERROR);

        it.setErrorGeneracion(msg);
        itemRepo.save(it);

        bloquearPorErrorTecnico(it.getPedido(), quien, msg);

        return it;
    }

    @Transactional
    public Pedido recalcularEstadoPedidoDesdeItems(Long pedidoId) {
        return recalcularEstadoPedidoDesdeItems(pedidoId, null, "Recalculo manual");
    }

    @Transactional
    public Pedido recalcularEstadoPedidoDesdeItems(Long pedidoId,Usuario quien, String motivo) {

        Pedido p=pedidoRepo.findByIdConItems(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        if (EnumSet.of(PedidoEstado.CANCELADO, PedidoEstado.ENVIADO, PedidoEstado.FINALIZADO).contains(p.getEstado())) {
            return p;
        }



        if (tieneIncidenciaAbierta(p.getId())) {
            cambiarEstadoControlado(p,PedidoEstado.BLOQUEADO, quien, "Incidencia abierta en el pedido", "AUTO_INCIDENCIA");
            return pedidoRepo.save(p);
        }

        if (hayItemConError(p)) {
            cambiarEstadoControlado(p, PedidoEstado.BLOQUEADO, quien,motivo != null ? motivo : "Bloqueado por error técnico", "AUTO_ITEMS");
            return pedidoRepo.save(p);
        }


        if (todosLosItemsGenerados(p)) {
            if (tienePagoAprobado(p.getId())) {
                cambiarEstadoControlado(p, PedidoEstado.IMPRIMIENDO, quien, motivo != null ? motivo : "Todos los STL generados", "AUTO_ITEMS");
            }
            return pedidoRepo.save(p);
        }

        if (hayItemPreparando(p)) {
            if (tienePagoAprobado(p.getId())) {
                cambiarEstadoControlado(p, PedidoEstado.PREPARANDO_ARCHIVOS,quien, motivo != null ? motivo : "Preparación técnica en curso", "AUTO_ITEMS");
            }
            return pedidoRepo.save(p);
        }

        if (p.getEmpleadoAsignado() != null && p.getEstado() == PedidoEstado.PENDIENTE && tienePagoAprobado(p.getId())) {
            cambiarEstadoControlado(p, PedidoEstado.ASIGNADO,quien, motivo != null ? motivo : "Pedido asignado", "AUTO_ITEMS");
        }


        return pedidoRepo.save(p);


    }

    @Transactional
    public Pedido refrescarWorkflowDesdeReglasExternas(Long pedidoId,Usuario actor, String motivo) {

        Pedido p = pedidoRepo.findByIdConItems(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        if (EnumSet.of(PedidoEstado.CANCELADO, PedidoEstado.ENVIADO).contains(p.getEstado())) {
            return p;
        }



        if (tieneIncidenciaAbierta(p.getId())) {
            cambiarEstadoControlado(p, PedidoEstado.BLOQUEADO, actor,motivo != null ? motivo : "Incidencia abierta","AUTO_REGLAS");
            return pedidoRepo.save(p);
        }

        if (p.getEstado() == PedidoEstado.BLOQUEADO) {
            if (!hayItemConError(p) && !tieneIncidenciaAbierta(p.getId())) {
                if (todosLosItemsGenerados(p) && tienePagoAprobado(p.getId())) {
                    cambiarEstadoControlado(p, PedidoEstado.IMPRIMIENDO, actor, "Reapertura automatica: items OK y sin incidencias","AUTO_REGLAS");
                } else if (hayItemPreparando(p) && tienePagoAprobado(p.getId())) {
                    cambiarEstadoControlado(p, PedidoEstado.PREPARANDO_ARCHIVOS, actor, "Reapertura automatica: trabajo tecnico en curso", "AUTO_REGLAS");
                } else if (p.getEmpleadoAsignado() != null && tienePagoAprobado(p.getId())) {
                    cambiarEstadoControlado(p, PedidoEstado.ASIGNADO, actor, "Reapertura automatica: pedido operativo","AUTO_REGLAS");
                } else {
                    cambiarEstadoControlado(p, PedidoEstado.PENDIENTE, actor, "Reapertura automatica: vuelve a pendiente", "AUTO_REGLAS");
                }
            }

            return pedidoRepo.save(p);


        }

        if (p.getEstado() ==PedidoEstado.PENDIENTE && p.getEmpleadoAsignado() != null && tienePagoAprobado(p.getId())) {
            cambiarEstadoControlado(p, PedidoEstado.ASIGNADO, actor, motivo != null ? motivo : "Pago confirmado y pedido asignado", "AUTO_REGLAS");
            return pedidoRepo.save(p);
        }



        return pedidoRepo.save(p);
    }





    @Transactional(readOnly = true)
    public List<PedidoEstadoHistorial> listarHistorial(Long pedidoId,Usuario quien) {

        Pedido p =verPedidoSiPermite(quien, pedidoId);
        if (p == null) throw new RuntimeException("No puedes ver este pedido");


        return historialRepo.findByPedidoIdConUsuario(pedidoId);
    }




    @Transactional(readOnly = true)
    public PagoEstado getEstadoPagoPedido(Long pedidoId) {

        Pago pago=pagoRepo.findTopByPedido_IdOrderByFechaCreacionDesc(pedidoId).orElse(null);
        return pago != null ? pago.getEstado() : null;

    }

    @Transactional(readOnly = true)
    public String getEstadoTextoCliente(Pedido pedido) {

        if (pedido == null) return "Desconocido";

        PagoEstado estadoPago =getEstadoPagoPedido(pedido.getId());

        if (pedido.getEstado() == PedidoEstado.CANCELADO) return "Cancelado";
        if (pedido.getEstado() == PedidoEstado.ENVIADO) return "Enviado";
        if (pedido.getEstado() == PedidoEstado.FINALIZADO) return "Finalizado";
        if (pedido.getEstado() == PedidoEstado.BLOQUEADO) return "Bloqueado / en revision";
        if (pedido.getEstado() == PedidoEstado.PREPARANDO_ARCHIVOS) return "En preparacion";
        if (pedido.getEstado() == PedidoEstado.ASIGNADO) return "Asignado";
        if (pedido.getEstado() == PedidoEstado.IMPRIMIENDO) return "Imprimiendo";

        if (pedido.getEstado() == PedidoEstado.PENDIENTE && estadoPago == PagoEstado.PAGADO) {

            if (pedido.getEmpleadoAsignado() == null) {
                return "Pagado · pendiente de asignacion";
            }
            return "Pagado · asignado";

        }


        if (pedido.getEstado() == PedidoEstado.PENDIENTE && estadoPago == PagoEstado.CANCELADO) {
            return "Pago cancelado";
        }

        if (pedido.getEstado() == PedidoEstado.PENDIENTE) {
            return "Pendiente de pago";

        }

        return pedido.getEstado().name();
    }





    @Transactional(readOnly = true)
    public boolean puedeClientePagarPedido(Pedido pedido,Usuario cliente) {

        if (pedido == null || cliente == null) return false;
        if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(cliente.getId())) return false;
        if (pedido.getEstado() == PedidoEstado.CANCELADO || pedido.getEstado() == PedidoEstado.ENVIADO) return false;


        PagoEstado estadoPago= getEstadoPagoPedido(pedido.getId());


        return estadoPago == null || estadoPago == PagoEstado.PENDIENTE || estadoPago == PagoEstado.CANCELADO;
    }




    @Transactional(readOnly= true)
    public boolean puedeClienteCancelarPedido(Pedido pedido, Usuario cliente) {

        if (pedido == null || cliente == null) return false;
        if (pedido.getCliente() == null || !pedido.getCliente().getId().equals(cliente.getId())) return false;
        if (pedido.getEstado() == PedidoEstado.CANCELADO || pedido.getEstado() == PedidoEstado.ENVIADO) return false;

        PagoEstado estadoPago =getEstadoPagoPedido(pedido.getId());
        return estadoPago == null || estadoPago == PagoEstado.PENDIENTE || estadoPago == PagoEstado.CANCELADO;

    }

    @Transactional
    public Pedido cancelarPedidoCliente(Long pedidoId, Usuario cliente) {

        Pedido p = pedidoRepo.findByIdConItems(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        if (!puedeClienteCancelarPedido(p, cliente)) {
            throw new RuntimeException("No puedes cancelar este pedido");
        }

        cambiarEstadoControlado(p, PedidoEstado.CANCELADO,cliente, "Cancelado por el cliente antes del pago", "CLIENTE");

        return pedidoRepo.save(p);
    }




    @Transactional
    public PedidoItem reintentarGeneracionItem(Long itemId,Usuario quien) {

        PedidoItem it = itemRepo.findByIdCompleto(itemId).orElseThrow(() -> new RuntimeException("Item no encontrado"));

        validarPermisoTecnico(it.getPedido(), quien);
        exigirPedidoOperable(it.getPedido());
        if (it.getEstadoGeneracion() != EstadoGeneracionStl.ERROR) {
            throw new RuntimeException("Ese item no esta en error");
        }


        it.setEstadoGeneracion(EstadoGeneracionStl.PENDIENTE);

        it.setErrorGeneracion(null);
        it.setGeneradoEn(null);
        it.setStlGeneradoRuta(null);
        itemRepo.save(it);

        refrescarWorkflowDesdeReglasExternas(
                it.getPedido().getId(),
                quien,
                "Item sacado de error para reintentar"
        );


        return it;
    }


    private void ejecutarAsignacion(Pedido p,Usuario empleado, String motivo) {


        if (empleado == null) throw new RuntimeException("Falta empleado");
        exigirPedidoOperable(p);
        if (empleado.getRol() !=Rol.EMPLEADO && empleado.getRol() != Rol.ADMINISTRADOR) {
            throw new RuntimeException("Solo empleados/admin pueden asignarse pedidos");
        }


        if (p.getEmpleadoAsignado() != null) {
            if (p.getEmpleadoAsignado().getId().equals(empleado.getId())) return;
            throw new RuntimeException("El pedido ya esta asignado");
        }
        if (!tienePagoAprobado(p.getId())) {
            throw new RuntimeException("No puedes asignarte un pedido que no esta pagado");
        }

        p.setEmpleadoAsignado(empleado);

        p.setFechaAsignacion(LocalDateTime.now());

        if (tienePagoAprobado(p.getId())) {
            cambiarEstadoControlado(p, PedidoEstado.ASIGNADO, empleado, motivo != null ? motivo : "Asignacion del pedido", "MANUAL");
        }

    }

    private void reabrirPedidoSegunContexto(Pedido p,Usuario quien, String motivo) {


        if (p.getEstado() !=PedidoEstado.BLOQUEADO) {
            throw new RuntimeException("Solo se puede reabrir un pedido bloqueado");
        }


        if (tieneIncidenciaAbierta(p.getId())) {

            throw new RuntimeException("No puedes reabrir: hay incidencias abiertas");
        }

        if (hayItemConError(p)) {
            throw new RuntimeException("No puedes reabrir: hay items con error");

        }

        if (todosLosItemsGenerados(p) && tienePagoAprobado(p.getId())) {

            cambiarEstadoControlado(p, PedidoEstado.IMPRIMIENDO, quien, motivo,"MANUAL");

            return;
        }

        if (hayItemPreparando(p) && tienePagoAprobado(p.getId())) {
            cambiarEstadoControlado(p, PedidoEstado.PREPARANDO_ARCHIVOS, quien, motivo, "MANUAL");
            return;

        }

        if (p.getEmpleadoAsignado() != null && tienePagoAprobado(p.getId())) {
            cambiarEstadoControlado(p, PedidoEstado.ASIGNADO, quien,motivo, "MANUAL");
            return;
        }

        cambiarEstadoControlado(p, PedidoEstado.PENDIENTE, quien, motivo, "MANUAL");
    }




    @Transactional(readOnly = true)
    public PedidoItem verItemTecnicoSiPermite(Long itemId, Usuario quien) {

        if (itemId == null) return null;
        if (quien == null) return null;


        PedidoItem it = itemRepo.findByIdCompleto(itemId).orElse(null);

        if (it == null) return null;
        if (it.getPedido() == null) return null;
        if (it.getModelo() == null) return null;

        if (quien.getRol() == Rol.ADMINISTRADOR) {
            return it;
        }


        if (quien.getRol() == Rol.EMPLEADO) {

            Pedido pedido= it.getPedido();

            if (pedido.getEmpleadoAsignado() == null) {

                if (pedido.getEstado() != PedidoEstado.PENDIENTE){
                    return null;

                }

                if (getEstadoPagoPedido(pedido.getId()) != PagoEstado.PAGADO) {
                    return null;
                }

                return it;
            }

            if (!pedido.getEmpleadoAsignado().getId().equals(quien.getId())) {
                return null;
            }


            return it;
        }


        return null;
    }




    private void moverPedidoATecnicoSiProcede(Pedido pedido,Usuario quien,String motivo) {

        if (pedido == null) return;
        if (!tienePagoAprobado(pedido.getId())) return;
        if (tieneIncidenciaAbierta(pedido.getId())) return;

        if (pedido.getEstado() == PedidoEstado.ASIGNADO) {
            cambiarEstadoControlado(pedido, PedidoEstado.PREPARANDO_ARCHIVOS, quien,motivo, "AUTO_TECNICO");
        }
    }



    private void bloquearPorErrorTecnico(Pedido pedido,Usuario quien, String motivo) {
        if (pedido == null) return;
        if (EnumSet.of(PedidoEstado.CANCELADO, PedidoEstado.ENVIADO, PedidoEstado.FINALIZADO).contains(pedido.getEstado())) {
            return;
        }
        cambiarEstadoControlado(pedido, PedidoEstado.BLOQUEADO, quien, motivo, "AUTO_ERROR");

        pedidoRepo.save(pedido);


    }




    private void validarPermisoWorkflow(Pedido p, Usuario quien,PedidoAccion accion) {
        if (p.getEstado() == PedidoEstado.CANCELADO) {

            throw new RuntimeException("El pedido esta cancelado y ya no admite cambios");

        }

        boolean esAdmin= quien.getRol() == Rol.ADMINISTRADOR;
        boolean esEmpleado = quien.getRol() == Rol.EMPLEADO;
        boolean esEmpleadoAsignado=esEmpleado&& p.getEmpleadoAsignado() != null
                && p.getEmpleadoAsignado().getId().equals(quien.getId());


        if (accion == PedidoAccion.ASIGNARME) {
            if (!esAdmin && !esEmpleado) {
                throw new RuntimeException("No puedes asignarte pedidos");
            }
            if (p.getEmpleadoAsignado() != null && !esEmpleadoAsignado) {
                throw new RuntimeException("El pedido ya esta asignado");

            }
            return;

        }

        if (accion == PedidoAccion.CANCELAR && p.getEstado() == PedidoEstado.PENDIENTE) {
            if (!esAdmin && !esEmpleado) {
                throw new RuntimeException("No puedes cancelar este pedido");
            }

            return;

        }

        if (!esAdmin && !esEmpleadoAsignado) {
            throw new RuntimeException("No puedes modificar el workflow de este pedido");
        }


        List<PedidoAccion> validas =accionesDisponibles(p.getId(), quien);
        if (!validas.contains(accion)) {
            throw new RuntimeException("La accion no es valida para el estado actual");
        }
    }




    private void exigirPedidoOperable(Pedido pedido) {
        if (pedido == null) throw new RuntimeException("Falta pedido");

        if (pedido.getEstado() == PedidoEstado.CANCELADO) {

            throw new RuntimeException("El pedido esta cancelado y ya no admite cambios");

        }
    }



    private void validarPermisoTecnico(Pedido pedido,Usuario quien) {

        if (quien == null) throw new RuntimeException("Falta usuario");

        boolean esAdmin = quien.getRol()== Rol.ADMINISTRADOR;
        boolean esEmpleadoAsignado= quien.getRol() == Rol.EMPLEADO
                && pedido.getEmpleadoAsignado() != null
                && pedido.getEmpleadoAsignado().getId().equals(quien.getId());

        if (!esAdmin && !esEmpleadoAsignado) {

            throw new RuntimeException("No puedes modificar este item");

        }
    }



    private void exigirMotivoSiHaceFalta(PedidoAccion accion,String motivo) {
        if ((accion == PedidoAccion.BLOQUEAR || accion == PedidoAccion.CANCELAR)&& (motivo == null || motivo.isBlank())) {
            throw new RuntimeException("Debes indicar un motivo");
        }

    }

    private void exigirPagoParaTrabajo(Pedido pedido) {
        if (!tienePagoAprobado(pedido.getId())) {

            throw new RuntimeException("No puedes avanzar el pedido sin pago confirmado");
        }

    }

    private void exigirSinIncidenciasAbiertas(Pedido pedido) {

        if (tieneIncidenciaAbierta(pedido.getId())) {
            throw new RuntimeException("No puedes avanzar el pedido con incidencias abiertas");
        }

    }




    private void cambiarEstadoControlado(Pedido pedido,PedidoEstado nuevo,
                                         Usuario actor,String motivo,String origen){


        if (pedido == null) throw new RuntimeException("Falta pedido");


        if (nuevo == null) throw new RuntimeException("Falta estado nuevo");

        PedidoEstado anterior= pedido.getEstado();
        if (anterior == nuevo) return;


        validarTransicion(anterior, nuevo);

        pedido.setEstado(nuevo);
        pedido.setFechaUltimoCambioEstado(LocalDateTime.now());
        pedido.setMotivoEstado(limpiarMotivo(motivo));


        PedidoEstadoHistorial h=new PedidoEstadoHistorial();
        h.setPedido(pedido);
        h.setEstadoAnterior(anterior);
        h.setEstadoNuevo(nuevo);
        h.setUsuario(actor);
        h.setMotivo(limpiarMotivo(motivo));
        h.setOrigen(origen == null || origen.isBlank() ? "DESCONOCIDO" : origen.trim());
        h.setFecha(LocalDateTime.now());
        historialRepo.save(h);


        if (pedido.getCliente() != null
                && pedido.getCliente().getEmail() != null) {
            try {
                emailService.enviarCambioEstadoPedido(
                        pedido.getCliente().getEmail(),
                        pedido.getId(),
                        nuevo.name()
                );
            } catch (Exception ex) {

                System.out.println("No se pudo enviar el correo de cambio de estado: " + ex.getMessage());

            }

        }
    }





    private void validarTransicion(PedidoEstado anterior,PedidoEstado nuevo) {

        if (anterior == null) return;
        if (anterior == nuevo) return;

        switch (anterior) {
            case PENDIENTE -> {
                if (nuevo != PedidoEstado.ASIGNADO
                        && nuevo != PedidoEstado.CANCELADO
                        && nuevo != PedidoEstado.BLOQUEADO) {
                    throw new RuntimeException("No se puede pasar de PENDIENTE a " + nuevo);
                }
            }
            case ASIGNADO -> {
                if (nuevo != PedidoEstado.PREPARANDO_ARCHIVOS
                        && nuevo != PedidoEstado.BLOQUEADO
                        && nuevo != PedidoEstado.CANCELADO) {
                    throw new RuntimeException("No se puede pasar de ASIGNADO a " + nuevo);
                }
            }
            case PREPARANDO_ARCHIVOS -> {
                if (nuevo != PedidoEstado.IMPRIMIENDO
                        && nuevo != PedidoEstado.BLOQUEADO
                        && nuevo != PedidoEstado.CANCELADO
                        && nuevo != PedidoEstado.ASIGNADO) {
                    throw new RuntimeException("No se puede pasar de PREPARANDO_ARCHIVOS a " + nuevo);
                }
            }
            case IMPRIMIENDO -> {
                if (nuevo != PedidoEstado.FINALIZADO
                        && nuevo != PedidoEstado.BLOQUEADO
                        && nuevo != PedidoEstado.ASIGNADO) {
                    throw new RuntimeException("No se puede pasar de IMPRIMIENDO a " + nuevo);
                }
            }
            case FINALIZADO -> {
                if (nuevo != PedidoEstado.ENVIADO
                        && nuevo != PedidoEstado.BLOQUEADO) {
                    throw new RuntimeException("No se puede pasar de FINALIZADO a " + nuevo);
                }
            }
            case BLOQUEADO -> {
                if (nuevo != PedidoEstado.PENDIENTE
                        && nuevo != PedidoEstado.ASIGNADO
                        && nuevo != PedidoEstado.PREPARANDO_ARCHIVOS
                        && nuevo != PedidoEstado.IMPRIMIENDO
                        && nuevo != PedidoEstado.FINALIZADO
                        && nuevo != PedidoEstado.CANCELADO) {
                    throw new RuntimeException("No se puede pasar de BLOQUEADO a " + nuevo);
                }
            }
            case ENVIADO, CANCELADO -> throw new RuntimeException("El pedido ysa esta cerrado para cambios");
            default -> throw new RuntimeException("Transicion no soportada");
        }
    }

    private PedidoAccion mapearEstadoAAccion(PedidoEstado actual,PedidoEstado nuevo) {

        if (actual == null || nuevo == null) return null;
        if (actual == nuevo) return null;

        return switch (nuevo) {

            case PREPARANDO_ARCHIVOS -> PedidoAccion.MARCAR_PREPARANDO_ARCHIVOS;
            case IMPRIMIENDO -> PedidoAccion.MARCAR_IMPRIMIENDO;
            case FINALIZADO -> PedidoAccion.MARCAR_FINALIZADO;
            case ENVIADO -> PedidoAccion.MARCAR_ENVIADO;
            case BLOQUEADO -> PedidoAccion.BLOQUEAR;
            case CANCELADO -> PedidoAccion.CANCELAR;
            default -> null;


        };
    }




    private boolean todosLosItemsGenerados(Pedido pedido) {
        List<PedidoItem> items =pedido.getItems();

        if (items == null || items.isEmpty()) return false;

        for (PedidoItem it : items) {

            if (it.getEstadoGeneracion() !=EstadoGeneracionStl.GENERADO) {
                return false;
            }

        }
        return true;
    }




    private boolean hayItemConError(Pedido pedido) {
        if (pedido.getItems() == null) return false;

        for (PedidoItem it : pedido.getItems()) {
            if (it.getEstadoGeneracion() == EstadoGeneracionStl.ERROR) {
                return true;
            }
        }

        return false;
    }



    private boolean hayItemPreparando(Pedido pedido) {
        if (pedido.getItems() == null) return false;


        for (PedidoItem it : pedido.getItems()) {
            if (it.getEstadoGeneracion() == EstadoGeneracionStl.JSON_APLICADO) {
                return true;
            }
        }

        return false;
    }





    private boolean tienePagoAprobado(Long pedidoId) {
        Pago pago=pagoRepo.findTopByPedido_IdOrderByFechaCreacionDesc(pedidoId).orElse(null);
        if (pago == null) return false;

        return pago.getEstado() == PagoEstado.PAGADO;
    }

    private boolean tieneIncidenciaAbierta(Long pedidoId) {

        return incidenciaRepo.existsByPedido_IdAndEstadoIn(
                pedidoId,
                List.of(EstadoIncidencia.ABIERTA, EstadoIncidencia.EN_PROCESO)
        );

    }

    private boolean tieneEtiquetaGenerada(Long pedidoId) {
        EtiquetaEnvio e=etiquetaRepo.findByPedido_Id(pedidoId).orElse(null);
        if (e == null) return false;

        boolean tieneTracking =e.getCodigoSeguimiento() != null && !e.getCodigoSeguimiento().isBlank();

        boolean tienePdf = e.getUrlPdf() != null && !e.getUrlPdf().isBlank();

        return tieneTracking || tienePdf;
    }



    private String limpiarMotivo(String motivo) {
        if (motivo== null) return null;
        motivo = motivo.trim();
        if (motivo.isBlank()) return null;
        if (motivo.length() <=500) return motivo;
        return motivo.substring(0, 500);
        
    }

    private String recortarError(String txt) {

        if (txt== null) return "Error desconocido";
        txt = txt.trim();
        if (txt.length() <= 250) return txt;
        return txt.substring(0,250);
    }
}